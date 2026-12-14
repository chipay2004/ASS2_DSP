package dsp.a2.pairs;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 3 ("join") mapper for the STATISTICS input (step 2's output).
 *
 * <p>Input: "part TAB r TAB N TAB T".
 * <br>Output: key = (part, r, TAG_STATS), value = "N TAB T".
 *
 * <p>Memory: O(1).
 */
public class PairsJoinStatsMapper extends Mapper<LongWritable, Text, JoinKey, Text> {

    private final JoinKey outKey = new JoinKey();
    private final Text outValue = new Text();

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String[] fields = value.toString().split("\t");
        outKey.set(Integer.parseInt(fields[0]), Long.parseLong(fields[1]), JoinKey.TAG_STATS);
        outValue.set(fields[2] + "\t" + fields[3]);
        context.write(outKey, outValue);
    }
}
