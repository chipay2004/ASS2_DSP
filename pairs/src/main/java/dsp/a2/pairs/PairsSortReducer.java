package dsp.a2.pairs;

import dsp.a2.common.OutputLine;
import dsp.a2.common.hadoop.OutputSortKey;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

/**
 * Step 5 ("sort") reducer: keys arrive already sorted; it only writes them in the contract format.
 *
 * <p>Output line (TextOutputFormat writes key TAB value): "w1 w2 w3 TAB 1.2345678900e-03",
 * with the probability formatted by {@link OutputLine#formatProbability(double)}.
 *
 * <p>Memory: O(1).
 */
public class PairsSortReducer extends Reducer<OutputSortKey, NullWritable, Text, Text> {

    private final Text outKey = new Text();
    private final Text outValue = new Text();

    @Override
    protected void reduce(OutputSortKey key, Iterable<NullWritable> values, Context context)
            throws IOException, InterruptedException {
                
            outKey.set(key.w1() + " " + key.w2() + " " + key.w3());
            outValue.set(OutputLine.formatProbability(key.probability()));
            context.write (outKey, outValue);
    }
}
