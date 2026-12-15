package dsp.a2.pairs;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Reducer;

import java.io.IOException;

/**
 * Step 2 ("groups") reducer – and also its combiner.
 *
 * <p>Input: one group "part TAB r" with all its {@link GroupStats}.
 * <br>Output: the same key with the sums → "part TAB r TAB N_r TAB T_r".
 *
 * <p>Memory: O(1).
 */
public class PairsGroupStatsReducer extends Reducer<Text, GroupStats, Text, GroupStats> {

    private final GroupStats result = new GroupStats();

    @Override
    protected void reduce(Text group, Iterable<GroupStats> values, Context context)
            throws IOException, InterruptedException {
        long types = 0;
        long occurrences = 0;

        for(GroupStats curr: values)
        {
            types += curr.types();
            occurrences += curr.occurrences();
        }

        result.set(types, occurrences);
        context.write(group, result);
    }
}
