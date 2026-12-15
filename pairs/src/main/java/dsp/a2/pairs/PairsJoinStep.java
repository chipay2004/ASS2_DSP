package dsp.a2.pairs;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.MultipleInputs;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

import java.io.IOException;

/**
 * Builds the Job of step 3 ("join"): every trigram gets N_r and T_r of its two groups, without holding
 * any table in memory (reduce-side join with secondary sort).
 *
 * <pre>
 *   input : &lt;outputBase&gt;/step1-count/   "w1 w2 w3 TAB r0 TAB r1"    → PairsJoinTrigramMapper
 *           &lt;outputBase&gt;/step2-groups/  "part TAB r TAB N TAB T"    → PairsJoinStatsMapper
 *   output: &lt;outputBase&gt;/step3-join/    "w1 w2 w3 TAB part TAB N TAB T"  (two lines per trigram)
 * </pre>
 * No combiner: nothing can be aggregated in a join.
 */
public final class PairsJoinStep {

    public static final int INDEX = 3;
    public static final String NAME = "join";
    /** "step3-join" */
    public static final String STEP_NAME = "step" + INDEX + "-" + NAME;

    private PairsJoinStep() {
    }

    public static String outputDir(RunParameters params) {
        return params.layout().stepDir(INDEX, NAME);
    }

    public static Job create(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, PairsDriver.IMPLEMENTATION + "-" + STEP_NAME);
        job.setJarByClass(PairsJoinStep.class);

        // Two inputs, each with its own mapper.
        MultipleInputs.addInputPath(job, new Path(PairsCountStep.outputDir(params)),
                TextInputFormat.class, PairsJoinTrigramMapper.class);
        MultipleInputs.addInputPath(job, new Path(PairsGroupStatsStep.outputDir(params)),
                TextInputFormat.class, PairsJoinStatsMapper.class);
        job.setMapOutputKeyClass(JoinKey.class);
        job.setMapOutputValueClass(Text.class);

        // Secondary sort: same group → same reducer, same reduce() call, statistics first.
        job.setPartitionerClass(JoinPartitioner.class);
        job.setGroupingComparatorClass(JoinGroupingComparator.class);

        job.setReducerClass(PairsJoinReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        JobSetup.configureReducers(job, params);
        FileOutputFormat.setOutputPath(job, new Path(outputDir(params)));
        return job;
    }
}
