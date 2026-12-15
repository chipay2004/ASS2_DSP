package dsp.a2.stripes;

import dsp.a2.common.CorpusFilter;
import dsp.a2.common.NGramRecord;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import java.io.IOException;
import org.apache.hadoop.io.LongWritable;
import org.apache.hadoop.io.Text;
import org.apache.hadoop.mapreduce.Mapper;

/**
 * Step 1 mapper. Reads one line of the Google 3-gram corpus, drops it if it contains a stop word,
 * decides its corpus part (0 or 1), and emits  "w1 w2"  ->  stripe { w3 : (c0, c1) }.
 *
 * <p>Example: the line "new york city TAB 1990 TAB 4 ..." that falls in part 0 is emitted as
 * key "new york", stripe {city: 4/0}.
 *
 * <p>The filtering, the part decision and the counters (including N) all come from the shared
 * {@link CorpusFilter} and {@link CommonCounters}, so Pairs and Stripes treat the corpus identically.
 */
public class StripesCountMapper extends Mapper<LongWritable, Text, Text, StripeWritable> {

    private CorpusFilter filter;
    private final Text outKey = new Text();
    private final StripeWritable outValue = new StripeWritable();

    @Override
    protected void setup(Context context) throws IOException {
        filter = CorpusFilter.forTrigrams(JobSetup.loadStopWords(context.getConfiguration()));
    }

    @Override
    protected void map(LongWritable key, Text value, Context context) throws IOException, InterruptedException {
        // The key (line number / offset) is ignored, only the line text matters.
        CorpusFilter.Outcome outcome = filter.apply(value.toString());
        CommonCounters.record(context, outcome);
        if (!outcome.isKept()) {
            return;
        }
        NGramRecord record = outcome.record();
        long count = record.matchCount();

        outKey.set(record.word(0) + " " + record.word(1));
        outValue.clear();
        if (outcome.part() == 0) {
            outValue.add(record.word(2), count, 0);
        } else {
            outValue.add(record.word(2), 0, count);
        }
        context.write(outKey, outValue);
    }
}
