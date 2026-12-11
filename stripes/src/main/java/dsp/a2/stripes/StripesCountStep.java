package dsp.a2.stripes;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.SequenceFileOutputFormat;

/** Builds the Hadoop job one merged stripe per word pair. */
public final class StripesCountStep {

    public static final String NAME = "step1-count";

    private StripesCountStep() {
    }

    public static Job createJob(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, "stripes-" + NAME);
        job.setJarByClass(StripesCountStep.class);

        job.setMapperClass(StripesCountMapper.class);
        if (JobSetup.localAggregation(job.getConfiguration())) {
            job.setCombinerClass(StripesMergeReducer.class);
        }
        job.setReducerClass(StripesMergeReducer.class);
        JobSetup.configureReducers(job, params);

        job.setMapOutputKeyClass(Text.class);
        job.setMapOutputValueClass(StripeWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(StripeWritable.class);

        JobSetup.configureCorpusInput(job, params);
        FileOutputFormat.setOutputPath(job, new Path(params.layout().stepDir(1, "count")));
        job.setOutputFormatClass(SequenceFileOutputFormat.class);
        return job;
    }
}