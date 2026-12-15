package dsp.a2.pairs;

import org.apache.hadoop.io.Writable;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * Two counters: occurrences in corpus part 0 and in corpus part 1.
 *
 * <p>Used as the value of step 1 ("count"). A mapper emits it for ONE dataset row, so exactly one of
 * the two counters is non-zero; the combiner and the reducer add them up, so the final value of a
 * trigram is (r0, r1).
 *
 * <p>Text form (what TextOutputFormat writes after the key): {@code r0 TAB r1}.
 */
public class PartCounts implements Writable {

    private long part0;
    private long part1;

    /** Needed by Hadoop (it creates the object by reflection, then calls readFields). */
    public PartCounts() {
    }

    public PartCounts(long part0, long part1) {
        this.part0 = part0;
        this.part1 = part1;
    }

    public void set(long part0, long part1) {
        this.part0 = part0;
        this.part1 = part1;
    }

    /** Sets the counters for one dataset row: {@code count} goes to its part, the other part is 0. */
    public void setForPart(int part, long count) {
        if (part == 0) {
            set(count, 0);
        } else if (part == 1) {
            set(0, count);
        } else {
            throw new IllegalArgumentException("part must be 0 or 1: " + part);
        }
    }

    public long part0() {
        return part0;
    }

    public long part1() {
        return part1;
    }

    @Override
    public void write(DataOutput out) throws IOException {
        out.writeLong(part0);
        out.writeLong(part1);
    }

    @Override
    public void readFields(DataInput in) throws IOException {
        part0 = in.readLong();
        part1 = in.readLong();
    }

    /** "r0 TAB r1" – the format of step 1's output after the trigram. */
    @Override
    public String toString() {
        return part0 + "\t" + part1;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof PartCounts)) {
            return false;
        }
        PartCounts other = (PartCounts) o;
        return part0 == other.part0 && part1 == other.part1;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(part0) * 31 + Long.hashCode(part1);
    }
}
