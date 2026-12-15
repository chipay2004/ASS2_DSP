package dsp.a2.pairs;

import dsp.a2.common.CorpusFilter;
import dsp.a2.common.RunParameters;
import dsp.a2.common.StopWords;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import dsp.a2.common.hadoop.StepRunner;
import dsp.a2.common.tools.OutputFiles;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.mapreduce.Counters;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.TaskCounter;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs step 1 for real (Hadoop LocalJobRunner, 2 reducers) on data/test-input.txt and checks every
 * trigram's (r0, r1) and N against a plain-Java computation with the same shared filter.
 */
class PairsCountStepTest {

    private static Path repoRoot() {
        return Paths.get(System.getProperty("repo.root", "..")).toAbsolutePath().normalize();
    }

    /** Expected "w1 w2 w3" → {r0, r1}, computed without Hadoop. */
    private static Map<String, long[]> expectedCounts(List<String> lines) {
        CorpusFilter filter = CorpusFilter.forTrigrams(StopWords.loadDefault());
        Map<String, long[]> counts = new TreeMap<>();
        for (String line : lines) {
            CorpusFilter.Outcome o = filter.apply(line);
            if (o.isKept()) {
                counts.computeIfAbsent(o.record().ngramText(), k -> new long[2])[o.part()] += o.record().matchCount();
            }
        }
        return counts;
    }

    private static Counters runStep1(boolean localAggregation, Map<String, long[]> actual) throws Exception {
        Path out = Files.createTempDirectory("pairs-step1").resolve("run");
        RunParameters params = RunParameters.parse(new String[]{
                repoRoot().resolve("data/test-input.txt").toString(), out.toString(),
                "--local-aggregation", String.valueOf(localAggregation),
                "--input-format", "text", "--reducers", "2"});
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, PairsDriver.IMPLEMENTATION);
        Job job = PairsCountStep.create(conf, params);
        assertTrue(StepRunner.run(job, PairsCountStep.STEP_NAME, params.layout().statsDir()));

        // Output lines: "w1 w2 w3 TAB r0 TAB r1", spread over 2 part files.
        for (String line : OutputFiles.readLines(Paths.get(PairsCountStep.outputDir(params)))) {
            String[] f = line.split("\t");
            assertEquals(3, f.length, "bad line: " + line);
            actual.put(f[0], new long[]{Long.parseLong(f[1]), Long.parseLong(f[2])});
        }
        return job.getCounters();
    }

    private static void assertSameCounts(Map<String, long[]> expected, Map<String, long[]> actual) {
        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, long[]> e : expected.entrySet()) {
            assertEquals(e.getValue()[0], actual.get(e.getKey())[0], "r0 of " + e.getKey());
            assertEquals(e.getValue()[1], actual.get(e.getKey())[1], "r1 of " + e.getKey());
        }
    }

    @Test
    void countsEveryTrigramWithoutLocalAggregation() throws Exception {
        List<String> lines = Files.readAllLines(repoRoot().resolve("data/test-input.txt"), StandardCharsets.UTF_8);
        Map<String, long[]> expected = expectedCounts(lines);
        Map<String, long[]> actual = new TreeMap<>();
        Counters c = runStep1(false, actual);

        assertSameCounts(expected, actual);
        long n = expected.values().stream().mapToLong(v -> v[0] + v[1]).sum();
        assertEquals(n, CommonCounters.value(c, CommonCounters.N_INSTANCES));
        // No combiner: every mapper record is sent to the reducers.
        assertEquals(0, c.findCounter(TaskCounter.COMBINE_OUTPUT_RECORDS).getValue());
        assertEquals(c.findCounter(TaskCounter.MAP_OUTPUT_RECORDS).getValue(),
                c.findCounter(TaskCounter.REDUCE_INPUT_RECORDS).getValue());
    }

    @Test
    void localAggregationGivesTheSameCountsWithFewerRecordsSent() throws Exception {
        List<String> lines = Files.readAllLines(repoRoot().resolve("data/test-input.txt"), StandardCharsets.UTF_8);
        Map<String, long[]> actual = new TreeMap<>();
        Counters c = runStep1(true, actual);

        assertSameCounts(expectedCounts(lines), actual);
        // With the combiner, rows of the same trigram are merged before the shuffle.
        assertTrue(c.findCounter(TaskCounter.REDUCE_INPUT_RECORDS).getValue()
                < c.findCounter(TaskCounter.MAP_OUTPUT_RECORDS).getValue());
    }
}
