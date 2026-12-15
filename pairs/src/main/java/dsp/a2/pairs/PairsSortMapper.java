package dsp.a2.pairs;

import dsp.a2.common.hadoop.OutputSortKey;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 5 ("sort") mapper.
 *
 * <p>Input: a line of step 4's output, "w1 w2 w3 TAB probability".
 * <br>Output: key = {@link OutputSortKey}(w1, w2, w3, probability), value = nothing.
 * Hadoop sorts the keys by the contract order (w1 w2 ascending, probability descending, w3 ascending).
 *
 * <p>Memory: O(1).
 */
public class PairsSortMapper extends Mapper<LongWritable, Text, OutputSortKey, NullWritable> {

    private final OutputSortKey outKey = new OutputSortKey();

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException
    {
        String[] fields = value.toString().split("\t");
        String[] words = fields[0].split(" ");
        outKey.set(words[0], words[1], words[2], Double.parseDouble(fields[1]));
        context.write(outKey, NullWritable.get());
    }
}
