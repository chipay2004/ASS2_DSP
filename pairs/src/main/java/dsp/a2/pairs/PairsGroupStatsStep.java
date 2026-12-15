package dsp.a2.pairs;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

import java.io.IOException;

/**
 * Builds the Job of step 2 ("groups"): for every group (part, r), N_r and T_r.
 *
 * <pre>
 *   input : &lt;outputBase&gt;/step1-count/   lines "w1 w2 w3 TAB r0 TAB r1"
 *   output: &lt;outputBase&gt;/step2-groups/  lines "part TAB r TAB N_r TAB T_r"
 * </pre>
 * With --local-aggregation true the reducer is also used as the combiner.
 */
public final class PairsGroupStatsStep {

    public static final int INDEX = 2;
    public static final String NAME = "groups";
    /** "step2-groups" */
    public static final String STEP_NAME = "step" + INDEX + "-" + NAME;

    private PairsGroupStatsStep() {
    }

    public static String outputDir(RunParameters params) {
        return params.layout().stepDir(INDEX, NAME);
    }

    public static Job create(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, PairsDriver.IMPLEMENTATION + "-" + STEP_NAME);
        job.setJarByClass(PairsGroupStatsStep.class);

        // Input: the text output of step 1 (not the corpus).
        job.setInputFormatClass(TextInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(PairsCountStep.outputDir(params)));

        job.setMapperClass(PairsGroupStatsMapper.class);
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(GroupStats.class);

        if (JobSetup.localAggregation(job.getConfiguration())) {
            job.setCombinerClass(PairsGroupStatsReducer.class);
        }

        job.setReducerClass(PairsGroupStatsReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(GroupStats.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        JobSetup.configureReducers(job, params);
        FileOutputFormat.setOutputPath(job, new Path(outputDir(params)));
        return job;
    }
}
