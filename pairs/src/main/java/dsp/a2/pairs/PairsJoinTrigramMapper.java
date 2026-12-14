package dsp.a2.pairs;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 3 ("join") mapper for the TRIGRAM input (step 1's output).
 *
 * <p>Input: "w1 w2 w3 TAB r0 TAB r1".
 * <br>Output: two records, one per group of the trigram:
 * <pre>
 *   key (0, r0, TAG_TRIGRAM) → "w1 w2 w3"
 *   key (1, r1, TAG_TRIGRAM) → "w1 w2 w3"
 * </pre>
 * Memory: O(1).
 */
public class PairsJoinTrigramMapper extends Mapper<LongWritable, Text, JoinKey, Text> {

    private final JoinKey outKey = new JoinKey();
    private final Text outValue = new Text();

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String[] fields = value.toString().split("\t");
        outKey.set(0, Long.parseLong(fields[1]), JoinKey.TAG_TRIGRAM);
        outValue.set(fields[0]);
        context.write(outKey, outValue);
        outKey.set(1, Long.parseLong(fields[2]), JoinKey.TAG_TRIGRAM);
        outValue.set(fields[0]);
        context.write(outKey, outValue);
    }
}
