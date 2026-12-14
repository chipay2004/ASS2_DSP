package dsp.a2.pairs;

import org.apache.hadoop.io.WritableComparable;
import org.apache.hadoop.io.WritableComparator;

/**
 * Step 3: decides which sorted keys form ONE reduce() call – by the group (part, r) only, ignoring the
 * tag. Together with the sort order of {@link JoinKey}, one call receives the statistics first and then
 * all the trigrams of the group.
 */
public class JoinGroupingComparator extends WritableComparator {

    public JoinGroupingComparator() {
        super(JoinKey.class, true);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public int compare(WritableComparable a, WritableComparable b) {
        return ((JoinKey) a).compareGroup((JoinKey) b);
    }
}
