package dsp.a2.stripes;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.SequenceFileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.SequenceFileOutputFormat;

/** Builds the Hadoop job of step 2 (rstats): the tables r -> (N_r, T_r) of part 0 and part 1. */
public final class StripesRStatsStep {

    public static final String NAME = "step2-rstats";

    private StripesRStatsStep() {
    }

    public static Job createJob(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, "stripes-" + NAME);
        job.setJarByClass(StripesRStatsStep.class);

        job.setMapperClass(StripesRStatsMapper.class);
        if (JobSetup.localAggregation(job.getConfiguration())) {
            job.setCombinerClass(StripesMergeReducer.class);
        }
        job.setReducerClass(StripesMergeReducer.class);
        job.setNumReduceTasks(1);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(StripeWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(StripeWritable.class);

        job.setInputFormatClass(SequenceFileInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(params.layout().stepDir(1, "count")));
        FileOutputFormat.setOutputPath(job, new Path(params.layout().stepDir(2, "rstats")));
        job.setOutputFormatClass(SequenceFileOutputFormat.class);
        return job;
    }
}