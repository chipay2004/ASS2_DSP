package dsp.a2.stripes;

import java.io.IOException;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

/**
 * Merges all stripes of one word pair "w1 w2" into a single stripe (the lecture's Hsum).
 *
 * <p>Used in step 1 as the REDUCER, and (when local aggregation is on) also as the COMBINER: the input
 * and output types are identical and merging is just addition, so running it on partial data on the
 * mapper machine is safe.
 *
 * <p>Memory: only one merged stripe (the third words of ONE pair) is held at a time.
 */
public class StripesMergeReducer extends Reducer<Text, StripeWritable, Text, StripeWritable> {

    private final StripeWritable merged = new StripeWritable();

    @Override
    protected void reduce(Text key, Iterable<StripeWritable> values, Context context)
            throws IOException, InterruptedException {
        merged.clear();
        for (StripeWritable stripe : values) {
            merged.merge(stripe);
        }
        context.write(key, merged);
    }
}
