package dsp.a2.stripes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.TaskCounter;
import org.junit.jupiter.api.Test;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.SequenceFile;
import org.apache.hadoop.io.Text;
import dsp.a2.common.CorpusFilter;
import dsp.a2.common.NGramRecord;
import dsp.a2.common.StopWords;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.TreeMap;

class StripesCountStepTest {

    private static Path repoRoot() {
        return Paths.get(System.getProperty("repo.root", "..")).toAbsolutePath().normalize();
    }

    /** The slow, simple way: build the expected stripes in plain Java, no Hadoop. */
    private static Map<String, StripeWritable> expectedStripes(Path input) throws IOException {
        CorpusFilter filter = CorpusFilter.forTrigrams(StopWords.loadDefault());
        Map<String, StripeWritable> result = new TreeMap<>();
        for (String line : Files.readAllLines(input, StandardCharsets.UTF_8)) {
            CorpusFilter.Outcome outcome = filter.apply(line);
            if (!outcome.isKept()) {
                continue;
            }
            NGramRecord record = outcome.record();
            String pair = record.word(0) + " " + record.word(1);
            StripeWritable stripe = result.computeIfAbsent(pair, k -> new StripeWritable());
            if (outcome.part() == 0) {
                stripe.add(record.word(2), record.matchCount(), 0);
            } else {
                stripe.add(record.word(2), 0, record.matchCount());
            }
        }
        return result;
    }

        /** Reads the SequenceFile(s) that step 1 wrote: word pair -> stripe as text. */
    private static Map<String, String> readStep1Output(Configuration conf, Path dir) throws IOException {
        Map<String, String> result = new TreeMap<>();
        List<Path> parts;
        try (Stream<Path> files = Files.list(dir)) {
            parts = files.filter(p -> p.getFileName().toString().startsWith("part-"))
                    .sorted()
                    .collect(Collectors.toList());
        }
        for (Path part : parts) {
            try (SequenceFile.Reader reader = new SequenceFile.Reader(conf,
                    SequenceFile.Reader.file(new org.apache.hadoop.fs.Path(part.toUri())))) {
                Text key = new Text();
                StripeWritable value = new StripeWritable();
                while (reader.next(key, value)) {
                    if (result.put(key.toString(), value.toString()) != null) {
                        throw new AssertionError("word pair appears twice in the output: " + key);
                    }
                }
            }
        }
        return result;
    }

        private static void runStep1AndCompare(boolean localAggregation) throws Exception {
        Path input = repoRoot().resolve("data/test-input.txt");
        Path outputBase = Files.createTempDirectory("stripes-step1").resolve("run");

        RunParameters params = new RunParameters(input.toString(), outputBase.toString(),
                localAggregation, RunParameters.InputFormat.TEXT, 2, null);
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, StripesDriver.IMPLEMENTATION);

        Job job = StripesCountStep.createJob(conf, params);
        assertTrue(job.waitForCompletion(false), "step 1 job failed");

        Map<String, StripeWritable> expectedStripes = expectedStripes(input);
        Map<String, String> expected = new TreeMap<>();
        long expectedN = 0;
        for (Map.Entry<String, StripeWritable> pair : expectedStripes.entrySet()) {
            expected.put(pair.getKey(), pair.getValue().toString());
            for (Map.Entry<String, long[]> cell : pair.getValue().entries()) {
                expectedN += cell.getValue()[0] + cell.getValue()[1];
            }
        }

        Map<String, String> actual = readStep1Output(conf, Paths.get(params.layout().stepDir(1, "count")));
        assertEquals(expected, actual);
        assertEquals(expectedN, CommonCounters.value(job.getCounters(), CommonCounters.N_INSTANCES));

        long combined = job.getCounters().findCounter(TaskCounter.COMBINE_OUTPUT_RECORDS).getValue();
        if (localAggregation) {
            assertTrue(combined > 0, "local aggregation is on but the combiner did not run");
        } else {
            assertEquals(0, combined, "local aggregation is off but a combiner ran");
        }
    }

    @Test
    void step1WithLocalAggregation() throws Exception {
        runStep1AndCompare(true);
    }

    @Test
    void step1WithoutLocalAggregation() throws Exception {
        runStep1AndCompare(false);
    }
}