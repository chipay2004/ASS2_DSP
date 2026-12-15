package dsp.a2.pairs;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

/**
 * Step 3 ("join") reducer: one call per group (part, r).
 *
 * <p>Input values, in this order (secondary sort): first the statistics "N TAB T", then the trigrams.
 * <br>Output: for every trigram, key = "w1 w2 w3", value = "part TAB N TAB T".
 *
 * <p>Memory: O(1) – only N and T of the current group are kept; trigrams are streamed, never stored.
 *
 * <p>Note: while you iterate over the values, Hadoop updates {@code key} to the key of the current
 * value, so {@code key.tag()} tells whether the current value is the statistics or a trigram.
 */
public class PairsJoinReducer extends Reducer<JoinKey, Text, Text, Text> {

    private final Text outKey = new Text();
    private final Text outValue = new Text();

    @Override
    protected void reduce(JoinKey key, Iterable<Text> values, Context context)
            throws IOException, InterruptedException {
        String n_t = "";
        for(Text curr: values)
        {
            if(key.tag() == JoinKey.TAG_STATS)
            {
                n_t = curr.toString();
            }
            else
            {
                outKey.set(curr);
                outValue.set(Integer.toString(key.part()) + "\t" + n_t);
                context.write(outKey, outValue);
            }

        }
    }
}
