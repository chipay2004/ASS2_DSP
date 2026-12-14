package dsp.a2.pairs;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 2 ("groups") mapper.
 *
 * <p>Input: a line of step 1's output, "w1 w2 w3 TAB r0 TAB r1".
 * <br>Output: two records per trigram:
 * <pre>
 *   key "0 TAB r0" → (1, r1)    the trigram is in group r0 of part 0; its count in part 1 is r1
 *   key "1 TAB r1" → (1, r0)    the trigram is in group r1 of part 1; its count in part 0 is r0
 * </pre>
 * Memory: O(1).
 */
public class PairsGroupStatsMapper extends Mapper<LongWritable, Text, Text, GroupStats> {

    private final Text outKey = new Text();
    private final GroupStats outValue = new GroupStats();

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String[] fields = value.toString().split("\t");
        outKey.set("0\t" + fields[1]);
        outValue.set(1, Long.parseLong(fields[2]));
        context.write(outKey, outValue);
        outKey.set("1\t" + fields[2]);
        outValue.set(1, Long.parseLong(fields[1]));
        context.write(outKey, outValue);
    }
}
