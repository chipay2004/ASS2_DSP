package dsp.a2.pairs;

import dsp.a2.common.DeletedEstimation;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

/**
 * Step 4 ("probability") reducer: one call per trigram.
 *
 * <p>Input values: exactly two, "part TAB N_r TAB T_r" for part 0 and for part 1 (in any order).
 * <br>Output: key = "w1 w2 w3", value = the probability as {@code Double.toString(p)} (exact value;
 * step 5 sorts by it and formats it for the final output).
 *
 * <pre>
 *   P = DeletedEstimation.probability(N_r of part 0, N_r of part 1, T_r of part 0, T_r of part 1, N)
 * </pre>
 * N (all instances in the corpus) is read once, in setup(), with {@code JobSetup.corpusN(conf)}.
 *
 * <p>Memory: O(1).
 */
public class PairsProbabilityReducer extends Reducer<Text, Text, Text, Text> {

    private long corpusN;
    private final Text outValue = new Text();

    @Override
    protected void setup(Context context) {
        corpusN = JobSetup.corpusN(context.getConfiguration());
    }

    @Override
    protected void reduce(Text trigram, Iterable<Text> values, Context context)
            throws IOException, InterruptedException {
        String[] fields;
        long nr0 = 0;
        long nr1 = 0;
        long tr01 = 0;
        long tr10 = 0;
        for(Text curr: values)
        {
            fields = curr.toString().split("\t");
            if(fields[0].equals("0"))
            {   
                nr0 = Long.valueOf(fields[1]);
                tr01 = Long.valueOf(fields[2]);
            }
            else
            {
                nr1= Long.valueOf(fields[1]);
                tr10 = Long.valueOf(fields[2]);
            }
        }
        double p = DeletedEstimation.probability(nr0, nr1, tr01, tr10, corpusN);
        outValue.set(Double.toString(p));
        context.write(trigram, outValue);
    }
}
