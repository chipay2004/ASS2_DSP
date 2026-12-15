package dsp.a2.pairs;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.StepRunner;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.conf.Configured;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;

/**
 * Entry point of the PAIRS implementation (Partner A). Runs the MapReduce steps one after the other.
 *
 * <p>Command line (shared contract, see {@link RunParameters}):
 * <pre>
 *   hadoop jar pairs-job.jar dsp.a2.pairs.PairsDriver [-D key=value ...] &lt;input&gt; &lt;outputBase&gt;
 *          --local-aggregation true|false [--input-format sequence|text] [--reducers N] [--stopwords PATH]
 * </pre>
 *
 * <p>Steps:
 * <ol>
 *   <li>{@link PairsCountStep} – r0 and r1 for every trigram; N from the counters.</li>
 *   <li>{@link PairsGroupStatsStep} – N_r and T_r for every group (part, r).</li>
 *   <li>{@link PairsJoinStep} – every trigram gets the statistics of its two groups (secondary sort, no memory).</li>
 *   <li>{@link PairsProbabilityStep} – the Deleted Estimation probability of every trigram (uses N).</li>
 *   <li>{@link PairsSortStep} – global sort into finalDir(), in the contract output format.</li>
 * </ol>
 * See docs/PAIRS_TASKS.md and docs/SHARED_CONTRACT.md.
 */
public class PairsDriver extends Configured implements Tool {

    public static final String IMPLEMENTATION = "pairs";

    public static void main(String[] args) throws Exception {
        System.exit(ToolRunner.run(new Configuration(), new PairsDriver(), args));
    }

    @Override
    public int run(String[] args) throws Exception {
        RunParameters params;
        try {
            params = RunParameters.parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(RunParameters.usage("PairsDriver"));
            return 2;
        }
        Configuration conf = getConf();
        JobSetup.apply(conf, params, IMPLEMENTATION);
        System.out.println("[" + IMPLEMENTATION + "] " + params);
        String statsDir = params.layout().statsDir();

        // Step 1: count r0 / r1 per trigram, and N.
        Job count = PairsCountStep.create(conf, params);
        if (!StepRunner.run(count, PairsCountStep.STEP_NAME, statsDir)) {
            return 1;
        }
        long n = CommonCounters.value(count.getCounters(), CommonCounters.N_INSTANCES);
        JobSetup.setCorpusN(conf, n);
        System.out.println("[" + IMPLEMENTATION + "] N = " + n);

        // Step 2: N_r and T_r for every group (part, r).
        Job groups = PairsGroupStatsStep.create(conf, params);
        if (!StepRunner.run(groups, PairsGroupStatsStep.STEP_NAME, statsDir)) {
            return 1;
        }
        //Step 3: join every trigram with the statistics of its two groups.
        Job join = PairsJoinStep.create(conf, params);
        if (!StepRunner.run(join, PairsJoinStep.STEP_NAME, statsDir)) {
            return 1;
        }
        // Step 4: the probability of every trigram (N comes from the configuration).
        Job probability = PairsProbabilityStep.create(conf, params);
        if (!StepRunner.run(probability, PairsProbabilityStep.STEP_NAME, statsDir)) {
            return 1;
        }

        // Step 5: global sort into <outputBase>/final, in the contract output format.
        Job sort = PairsSortStep.create(conf, params);
        if (!StepRunner.run(sort, PairsSortStep.STEP_NAME, statsDir)) {
            return 1;
        }
        System.out.println("[" + IMPLEMENTATION + "] done: " + PairsSortStep.outputDir(params));
        return 0;
    }
}
