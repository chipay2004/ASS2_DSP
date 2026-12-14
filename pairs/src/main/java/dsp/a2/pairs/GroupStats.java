package dsp.a2.pairs;

import org.apache.hadoop.io.Writable;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Step 2 ("groups") value: statistics of one group (part, r).
 *
 * <ul>
 *   <li>{@code types} – how many trigrams are in the group (N_r).</li>
 *   <li>{@code occurrences} – how many times they occur, together, in the OTHER part (T_r).</li>
 * </ul>
 * A mapper emits (1, count in the other part) for one trigram; the combiner and reducer add them up.
 *
 * <p>Text form: {@code types TAB occurrences}.
 */
public class GroupStats implements Writable {

    private long types;
    private long occurrences;

    /** Needed by Hadoop. */
    public GroupStats() {
    }

    public GroupStats(long types, long occurrences) {
        set(types, occurrences);
    }

    public void set(long types, long occurrences) {
        this.types = types;
        this.occurrences = occurrences;
    }

    public long types() {
        return types;
    }

    public long occurrences() {
        return occurrences;
    }

    @Override
    public void write(DataOutput out) throws IOException {
        out.writeLong(types);
        out.writeLong(occurrences);
    }

    @Override
    public void readFields(DataInput in) throws IOException 
    {
        types = in.readLong();
        occurrences = in.readLong();
    }

    /** "types TAB occurrences" */
    @Override
    public String toString() 
    {
        return Long.toString(types) + "\t" + Long.toString(occurrences);
    }
    
}
