package dsp.a2.stripes;

import java.io.IOException;
import java.util.Map;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

/**
 * Step 2 mapper. Reads the stripes of step 1 (word pair -> {w3: r0/r1}) and, for every trigram
 * emits its contribution to the r-statistics of part 0 and of part 1.
 */
public class StripesRStatsMapper extends Mapper<Text, StripeWritable, Text, StripeWritable> {

    private static final Text PART_0 = new Text("0");
    private static final Text PART_1 = new Text("1");

    private final StripeWritable h0 = new StripeWritable();
    private final StripeWritable h1 = new StripeWritable();

    @Override
    protected void map(Text pair, StripeWritable stripe, Context context)
            throws IOException, InterruptedException {
        h0.clear();
        h1.clear();
        for (Map.Entry<String, long[]> cell : stripe.entries()) {
            long r0 = cell.getValue()[0];
            long r1 = cell.getValue()[1];
            h0.add(Long.toString(r0), 1, r1);
            h1.add(Long.toString(r1), 1, r0);
        }
        context.write(PART_0, h0);
        context.write(PART_1, h1);
    }
}