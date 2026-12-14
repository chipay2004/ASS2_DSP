package dsp.a2.pairs;

import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 4 ("probability") mapper.
 *
 * <p>Input: a line of step 3's output, "w1 w2 w3 TAB part TAB N_r TAB T_r".
 * <br>Output: key = "w1 w2 w3", value = "part TAB N_r TAB T_r" – so the two lines of a trigram
 * (one per part) meet in the same reduce() call.
 *
 * <p>Memory: O(1).
 */
public class PairsProbabilityMapper extends Mapper<LongWritable, Text, Text, Text> {

    private final Text outKey = new Text();
    private final Text outValue = new Text();

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        String[] fields = value.toString().split("\t", 2);
        outKey.set(fields[0]);
        outValue.set(fields[1]);
        context.write(outKey, outValue);
    }
}
