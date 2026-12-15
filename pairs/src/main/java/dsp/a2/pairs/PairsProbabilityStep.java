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
 * Builds the Job of step 4 ("probability"): the Deleted Estimation probability of every trigram.
 *
 * <pre>
 *   input : &lt;outputBase&gt;/step3-join/          "w1 w2 w3 TAB part TAB N_r TAB T_r"  (two lines per trigram)
 *   output: &lt;outputBase&gt;/step4-probability/   "w1 w2 w3 TAB probability"
 * </pre>
 * Needs N in the configuration ({@code JobSetup.setCorpusN}, done by the driver after step 1).
 * No combiner: the two lines of a trigram must reach the reducer as they are.
 */
public final class PairsProbabilityStep {

    public static final int INDEX = 4;
    public static final String NAME = "probability";
    /** "step4-probability" */
    public static final String STEP_NAME = "step" + INDEX + "-" + NAME;

    private PairsProbabilityStep() {
    }

    public static String outputDir(RunParameters params) {
        return params.layout().stepDir(INDEX, NAME);
    }

    public static Job create(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, PairsDriver.IMPLEMENTATION + "-" + STEP_NAME);
        job.setJarByClass(PairsProbabilityStep.class);

        job.setInputFormatClass(TextInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(PairsJoinStep.outputDir(params)));

        job.setMapperClass(PairsProbabilityMapper.class);
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(Text.class);

        job.setReducerClass(PairsProbabilityReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        JobSetup.configureReducers(job, params);
        FileOutputFormat.setOutputPath(job, new Path(outputDir(params)));
        return job;
    }
}
