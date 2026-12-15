package dsp.a2.stripes;

import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.StepRunner;
import org.apache.hadoop.mapreduce.Job;
import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.conf.Configured;
import org.apache.hadoop.util.Tool;
import org.apache.hadoop.util.ToolRunner;

/**
 * Entry point of the STRIPES implementation (Partner B). SKELETON ONLY – the algorithm is not implemented.
 *
 * <p>Command line (shared contract, see {@link RunParameters}):
 * <pre>
 *   hadoop jar stripes-job.jar [-D key=value ...] &lt;input&gt; &lt;outputBase&gt; --local-aggregation true|false
 *          [--input-format sequence|text] [--reducers N] [--stopwords PATH]
 * </pre>
 * The final knowledge base must be written to {@code new OutputLayout(outputBase).finalDir()} and each
 * step's statistics through {@code StepRunner.run(job, stepName, layout.statsDir())}.
 *
 * <p>See docs/STRIPES_TASKS.md for the work plan and docs/SHARED_CONTRACT.md for the rules.
 */
public class StripesDriver extends Configured implements Tool {

    public static final String IMPLEMENTATION = "stripes";

    public static void main(String[] args) throws Exception {
        System.exit(ToolRunner.run(new Configuration(), new StripesDriver(), args));
    }

    @Override
    public int run(String[] args) throws Exception {
        RunParameters params;
        try {
            params = RunParameters.parse(args);
        } catch (IllegalArgumentException e) {
            System.err.println("Error: " + e.getMessage());
            System.err.println(RunParameters.usage("StripesDriver"));
            return 2;
        }
        Configuration conf = getConf();
        JobSetup.apply(conf, params, IMPLEMENTATION);
        System.out.println("[" + IMPLEMENTATION + "] " + params);

         // Step 1: count
        Job countJob = StripesCountStep.createJob(conf, params);
        if (!StepRunner.run(countJob, StripesCountStep.NAME, params.layout().statsDir())) {
            return 1;
        }
        long n = CommonCounters.value(countJob.getCounters(), CommonCounters.N_INSTANCES);
        JobSetup.setCorpusN(conf, n);
        System.out.println("[" + IMPLEMENTATION + "] N = " + n);

        // Step 2: r statistics
        Job rStatsJob = StripesRStatsStep.createJob(conf, params);
        if (!StepRunner.run(rStatsJob, StripesRStatsStep.NAME, params.layout().statsDir())) {
            return 1;
        }

                Job probJob = StripesProbStep.createJob(conf, params);
        if (!StepRunner.run(probJob, StripesProbStep.NAME, params.layout().statsDir())) {
            return 1;
        }

        Job sortJob = StripesSortStep.createJob(conf, params);
        if (!StepRunner.run(sortJob, StripesSortStep.NAME, params.layout().statsDir())) {
            return 1;
        }
        return 0;
    }
}
