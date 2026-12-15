package dsp.a2.pairs;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

/**
 * Step 1 ("count") reducer – and also its combiner (local aggregation).
 *
 * <p>Input: one trigram with all of its {@link PartCounts} (one per row, or partial sums from combiners).
 * <br>Output: the same trigram with the summed counts → "w1 w2 w3 TAB r0 TAB r1".
 *
 * <p>It can serve as the combiner because adding numbers can be done in any order and in pieces,
 * and its input and output types are the same.
 *
 * <p>Memory: O(1) – two running sums; the values are streamed, never stored.
 */
public class PairsCountReducer extends Reducer<Text, PartCounts, Text, PartCounts> {

    private final PartCounts result = new PartCounts();

    @Override
    protected void reduce(Text trigram, Iterable<PartCounts> counts, Context context)
            throws IOException, InterruptedException {
        long part0 = 0;
        long part1 = 0;
        for (PartCounts c : counts) {
            part0 += c.part0();
            part1 += c.part1();
        }
        result.set(part0, part1);
        context.write(trigram, result);
    }
}
