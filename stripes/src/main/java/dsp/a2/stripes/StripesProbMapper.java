package dsp.a2.stripes;

import dsp.a2.common.DeletedEstimation;
import dsp.a2.common.hadoop.OutputSortKey;
import java.util.Map;
import org.apache.hadoop.io.NullWritable;
import dsp.a2.common.hadoop.JobSetup;
import java.io.IOException;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.fs.FileStatus;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

public class StripesProbMapper extends Mapper<Text, StripeWritable, OutputSortKey, NullWritable> {

    static final String RSTATS_DIR = "stripes.rstats.dir";

    private final StripeWritable[] hsum = { new StripeWritable(), new StripeWritable() };
    private long n;
    private final OutputSortKey outKey = new OutputSortKey();

    @Override
    protected void setup(Context context) throws IOException, InterruptedException {
        Configuration conf = context.getConfiguration();
        n = JobSetup.corpusN(conf);

        Path dir = new Path(conf.get(RSTATS_DIR));
        FileSystem fs = dir.getFileSystem(conf);
        for (FileStatus status : fs.listStatus(dir)) {
            if (!status.getPath().getName().startsWith("part-")) {
                continue;
            }
            try (SequenceFile.Reader reader =
                    new SequenceFile.Reader(conf, SequenceFile.Reader.file(status.getPath()))) {
                Text key = new Text();
                StripeWritable value = new StripeWritable();
                while (reader.next(key, value)) {
                    hsum[Integer.parseInt(key.toString())].merge(value);
                }
            }
        }
    }

        @Override
    protected void map(Text pair, StripeWritable stripe, Context context) throws IOException, InterruptedException {
        
        String[] words = pair.toString().split(" ");
        
        for (Map.Entry<String, long[]> cell : stripe.entries()) {
            long r0 = cell.getValue()[0];
            long r1 = cell.getValue()[1];
            long[] row0 = hsum[0].get(Long.toString(r0));
            long[] row1 = hsum[1].get(Long.toString(r1));
            double p = DeletedEstimation.probability(row0[0], row1[0], row0[1], row1[1], n);
            outKey.set(words[0], words[1], cell.getKey(), p);
            context.write(outKey, NullWritable.get());
        }
    }
}