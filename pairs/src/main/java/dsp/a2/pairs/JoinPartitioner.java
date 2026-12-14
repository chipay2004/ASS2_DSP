package dsp.a2.pairs;

import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Partitioner;

/**
 * Step 3: chooses the reducer by the group (part, r) only – NOT by the tag – so a group's statistics
 * record and all of its trigrams go to the same reducer.
 */
public class JoinPartitioner extends Partitioner<JoinKey, Text> {

    @Override
    public int getPartition(JoinKey key, Text value, int numReducers) {
        // hashCode() of JoinKey uses only (part, r). "& MAX_VALUE" makes it non-negative.
        return (key.hashCode() & Integer.MAX_VALUE) % numReducers;
    }
}
