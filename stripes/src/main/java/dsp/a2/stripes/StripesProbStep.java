package dsp.a2.stripes;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.OutputSortKey;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.SequenceFileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.SequenceFileOutputFormat;

public class StripesProbStep {

    public static final String NAME = "step3-prob";

    public static Job createJob(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, "stripes-" + NAME);
        job.setJarByClass(StripesProbStep.class);

        job.setMapperClass(StripesProbMapper.class);
        job.setNumReduceTasks(0);

        job.getConfiguration().set(StripesProbMapper.RSTATS_DIR,
                params.layout().stepDir(2, "rstats"));

        job.setOutputKeyClass(OutputSortKey.class);
        job.setOutputValueClass(NullWritable.class);

        job.setInputFormatClass(SequenceFileInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(params.layout().stepDir(1, "count")));

        FileOutputFormat.setOutputPath(job, new Path(params.layout().stepDir(3, "prob")));
        job.setOutputFormatClass(SequenceFileOutputFormat.class);
        return job;
    }
}