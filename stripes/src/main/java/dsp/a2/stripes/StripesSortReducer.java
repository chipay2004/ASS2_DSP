package dsp.a2.stripes;

import dsp.a2.common.hadoop.OutputSortKey;
import java.io.IOException;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

public class StripesSortReducer extends Reducer<OutputSortKey, NullWritable, Text, NullWritable> {

    private final Text line = new Text();

    @Override
    protected void reduce(OutputSortKey key, Iterable<NullWritable> values, Context context) throws IOException, InterruptedException {
        
        line.set(key.toOutputLine().format());
        context.write(line, NullWritable.get());
    }
}