package dsp.a2.pairs;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.OutputSortKey;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.TextInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

import java.io.IOException;

/**
 * Builds the Job of step 5 ("sort"): the final knowledge base, globally sorted, in the contract format.
 *
 * <pre>
 *   input : &lt;outputBase&gt;/step4-probability/   "w1 w2 w3 TAB probability"
 *   output: &lt;outputBase&gt;/final/                "w1 w2 w3 TAB 1.2345678900e-03", part files in global order
 * </pre>
 * Sorting is done by Hadoop (key = OutputSortKey); {@link FirstLetterPartitioner} keeps the order across
 * the part files. No combiner.
 */
public final class PairsSortStep {

    public static final int INDEX = 5;
    public static final String NAME = "sort";
    /** "step5-sort" */
    public static final String STEP_NAME = "step" + INDEX + "-" + NAME;

    private PairsSortStep() {
    }

    /** The final output directory of the run (not a stepK- directory). */
    public static String outputDir(RunParameters params) {
        return params.layout().finalDir();
    }

    public static Job create(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, PairsDriver.IMPLEMENTATION + "-" + STEP_NAME);
        job.setJarByClass(PairsSortStep.class);

        job.setInputFormatClass(TextInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(PairsProbabilityStep.outputDir(params)));

        job.setMapperClass(PairsSortMapper.class);
        job.setMapOutputKeyClass(OutputSortKey.class);
        job.setMapOutputValueClass(NullWritable.class);

        job.setPartitionerClass(FirstLetterPartitioner.class);

        job.setReducerClass(PairsSortReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(Text.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        JobSetup.configureReducers(job, params);
        FileOutputFormat.setOutputPath(job, new Path(outputDir(params)));
        return job;
    }
}
