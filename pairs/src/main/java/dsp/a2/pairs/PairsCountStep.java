package dsp.a2.pairs;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

import java.io.IOException;

/**
 * Builds the Job of step 1 ("count"): for every trigram, how many times it occurs in part 0 and in part 1.
 *
 * <pre>
 *   input : the corpus (text or SequenceFile, see --input-format)
 *   output: &lt;outputBase&gt;/step1-count/part-r-*   lines "w1 w2 w3 TAB r0 TAB r1"
 *   side effect: CommonCounters.N_INSTANCES = N (read by the driver after the job)
 * </pre>
 * With --local-aggregation true the reducer is also used as the combiner.
 */
public final class PairsCountStep {

    public static final int INDEX = 1;
    public static final String NAME = "count";
    /** Name used for the statistics file and the job: "step1-count". */
    public static final String STEP_NAME = "step" + INDEX + "-" + NAME;

    private PairsCountStep() {
    }

    /** The output directory of this step for the given run. */
    public static String outputDir(RunParameters params) {
        return params.layout().stepDir(INDEX, NAME);
    }

    public static Job create(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, PairsDriver.IMPLEMENTATION + "-" + STEP_NAME);
        job.setJarByClass(PairsCountStep.class);

        JobSetup.configureCorpusInput(job, params);
        job.setMapperClass(PairsCountMapper.class);
        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(PartCounts.class);

        if (JobSetup.localAggregation(job.getConfiguration())) {
            job.setCombinerClass(PairsCountReducer.class);
        }

        job.setReducerClass(PairsCountReducer.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(PartCounts.class);
        job.setOutputFormatClass(TextOutputFormat.class);
        JobSetup.configureReducers(job, params);
        FileOutputFormat.setOutputPath(job, new Path(outputDir(params)));
        return job;
    }
}
