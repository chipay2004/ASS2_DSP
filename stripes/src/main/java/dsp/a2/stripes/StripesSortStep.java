package dsp.a2.stripes;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.OutputSortKey;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.Mapper;
import org.apache.hadoop.mapreduce.lib.input.FileInputFormat;
import org.apache.hadoop.mapreduce.lib.input.SequenceFileInputFormat;
import org.apache.hadoop.mapreduce.lib.output.FileOutputFormat;
import org.apache.hadoop.mapreduce.lib.output.TextOutputFormat;

public class StripesSortStep {

    public static final String NAME = "step4-sort";

    public static Job createJob(Configuration conf, RunParameters params) throws IOException {
        Job job = Job.getInstance(conf, "stripes-" + NAME);
        job.setJarByClass(StripesSortStep.class);

        job.setMapperClass(Mapper.class);
        job.setReducerClass(StripesSortReducer.class);
        job.setNumReduceTasks(1);

        job.setMapOutputKeyClass(OutputSortKey.class);
        job.setMapOutputValueClass(NullWritable.class);
        job.setOutputKeyClass(Text.class);
        job.setOutputValueClass(NullWritable.class);

        job.setInputFormatClass(SequenceFileInputFormat.class);
        FileInputFormat.addInputPath(job, new Path(params.layout().stepDir(3, "prob")));

        FileOutputFormat.setOutputPath(job, new Path(params.layout().finalDir()));
        job.setOutputFormatClass(TextOutputFormat.class);
        return job;
    }
}