package dsp.a2.pairs;

import org.apache.hadoop.io.WritableComparable;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Step 3 ("join") key: a group (part, r) plus a tag that says what kind of record this is.
 *
 * <ul>
 *   <li>{@link #TAG_STATS} (0) – the group's statistics, from step 2.</li>
 *   <li>{@link #TAG_TRIGRAM} (1) – a trigram that belongs to the group, from step 1.</li>
 * </ul>
 * Keys are sorted by part, then r, then tag; so inside every group the statistics record comes first.
 * {@link JoinPartitioner} and {@link JoinGroupingComparator} ignore the tag, so the whole group reaches
 * one reducer in one reduce() call ("secondary sort").
 */
public class JoinKey implements WritableComparable<JoinKey> {

    public static final int TAG_STATS = 0;
    public static final int TAG_TRIGRAM = 1;

    private int part;
    private long r;
    private int tag;

    /** Needed by Hadoop. */
    public JoinKey() {
    }

    public void set(int part, long r, int tag) {
        this.part = part;
        this.r = r;
        this.tag = tag;
    }

    public int part() {
        return part;
    }

    public long r() {
        return r;
    }

    public int tag() {
        return tag;
    }

    @Override
    public void write(DataOutput out) throws IOException {
        out.writeInt(part);
        out.writeLong(r);
        out.writeInt(tag);
    }

    @Override
    public void readFields(DataInput in) throws IOException {
        part = in.readInt();
        r = in.readLong();
        tag = in.readInt();
    }

    /** Order of the group only (part, then r) – shared with the partitioner and grouping comparator. */
    public int compareGroup(JoinKey other) {
        int c = Integer.compare(part, other.part);
        return c != 0 ? c : Long.compare(r, other.r);
    }

    /** Full sort order: group, then tag (statistics before trigrams). */
    @Override
    public int compareTo(JoinKey other) {
        int c = compareGroup(other);
        return c != 0 ? c : Integer.compare(tag, other.tag);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof JoinKey && compareTo((JoinKey) o) == 0;
    }

    /** Group only (part, r): consistent with equals, and used by the partitioner. */
    @Override
    public int hashCode() {
        return 31 * Long.hashCode(r) + part;
    }

    @Override
    public String toString() {
        return part + "\t" + r + "\t" + tag;
    }
}
