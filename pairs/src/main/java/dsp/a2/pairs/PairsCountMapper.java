package dsp.a2.pairs;

import dsp.a2.common.CorpusFilter;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

import java.io.IOException;

/**
 * Step 1 ("count") mapper – reads the raw corpus.
 *
 * <p>Input: one dataset row ("w1 w2 w3 TAB year TAB count ..."); the key (row number / offset) is ignored.
 * <br>Output: key = "w1 w2 w3", value = {@link PartCounts} with the row's count in its part
 * (e.g. a part-0 row with count 2 emits (2, 0)).
 *
 * <p>Rows that are malformed, not trigrams, or contain a stop word are dropped by the shared
 * {@link CorpusFilter}; {@link CommonCounters} counts every row and sums N.
 *
 * <p>Memory: O(1) – only the stop-word list (a few hundred words) and two reusable output objects.
 */
public class PairsCountMapper extends Mapper<LongWritable, Text, Text, PartCounts> {

    private CorpusFilter filter;
    private final Text outKey = new Text();
    private final PartCounts outValue = new PartCounts();

    @Override
    protected void setup(Context context) throws IOException {
        filter = CorpusFilter.forTrigrams(JobSetup.loadStopWords(context.getConfiguration()));
    }

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        CorpusFilter.Outcome outcome = filter.apply(value.toString());
        CommonCounters.record(context, outcome);
        if (!outcome.isKept()) {
            return;
        }
        outKey.set(outcome.record().ngramText());
        outValue.setForPart(outcome.part(), outcome.record().matchCount());
        context.write(outKey, outValue);
    }
}
