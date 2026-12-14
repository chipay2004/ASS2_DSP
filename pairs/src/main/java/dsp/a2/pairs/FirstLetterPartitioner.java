package dsp.a2.pairs;

import dsp.a2.common.hadoop.OutputSortKey;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.mapreduce.Partitioner;

import java.nio.charset.StandardCharsets;

/**
 * Step 5 ("sort"): a RANGE partitioner by the first letter of w1, so the final output is globally sorted.
 *
 * <p>Every reducer sorts only its own keys. With a hash partitioner each part file would be sorted but the
 * concatenation would not. Here the reducer number never decreases when the key grows:
 * <pre>
 *   first byte of w1 &lt; 'a'   (capitals, digits, symbols)  → reducer 0
 *   'a' .. 'z'                                            → spread evenly over 0 .. n-1
 *   first byte of w1 &gt; 'z'   (non-English letters)        → reducer n-1
 * </pre>
 * So everything in part-r-00000 &lt; everything in part-r-00001 &lt; ... and reading the part files in name
 * order gives the contract order (keys compare w1 by its UTF-8 bytes first – see OutputLine.compareUtf8).
 *
 * <p>The split is not perfectly balanced (more words start with 's' than with 'x'), but it is correct, needs
 * no sampling and keeps O(1) memory.
 */
public class FirstLetterPartitioner extends Partitioner<OutputSortKey, NullWritable> {

    @Override
    public int getPartition(OutputSortKey key, NullWritable value, int numReducers) {
        byte[] w1 = key.w1().getBytes(StandardCharsets.UTF_8);
        int first = w1.length == 0 ? 0 : (w1[0] & 0xff);   // unsigned byte, same as the sort order
        if (first < 'a') {
            return 0;
        }
        if (first > 'z') {
            return numReducers - 1;
        }
        return (first - 'a') * numReducers / 26;
    }
}
