package dsp.a2.pairs;

import dsp.a2.common.CorpusFilter;
import dsp.a2.common.RunParameters;
import dsp.a2.common.StopWords;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import dsp.a2.common.hadoop.StepRunner;
import dsp.a2.common.tools.OutputFiles;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.mapreduce.TaskCounter;
import org.apache.hadoop.mapreduce.Job;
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
 * Runs steps 1 and 2 for real (LocalJobRunner, 2 reducers) on data/test-input.txt and checks every group
 * "part TAB r" → (N_r, T_r) against a plain-Java computation.
 */
class PairsGroupStatsStepTest {

    private static Path repoRoot() {
        return Paths.get(System.getProperty("repo.root", "..")).toAbsolutePath().normalize();
    }

    /** Expected "part TAB r" → {N_r, T_r}, computed without Hadoop from the per-trigram counts. */
    private static Map<String, long[]> expectedGroups() throws Exception {
        List<String> lines = Files.readAllLines(repoRoot().resolve("data/test-input.txt"), StandardCharsets.UTF_8);
        CorpusFilter filter = CorpusFilter.forTrigrams(StopWords.loadDefault());
        Map<String, long[]> counts = new TreeMap<>();
        for (String line : lines) {
            CorpusFilter.Outcome o = filter.apply(line);
            if (o.isKept()) {
                counts.computeIfAbsent(o.record().ngramText(), k -> new long[2])[o.part()] += o.record().matchCount();
            }
        }
        Map<String, long[]> groups = new TreeMap<>();
        for (long[] c : counts.values()) {
            long[] g0 = groups.computeIfAbsent("0\t" + c[0], k -> new long[2]);
            g0[0] += 1;
            g0[1] += c[1];
            long[] g1 = groups.computeIfAbsent("1\t" + c[1], k -> new long[2]);
            g1[0] += 1;
            g1[1] += c[0];
        }
        return groups;
    }

    private static Job runSteps1And2(boolean localAggregation, Map<String, long[]> actual) throws Exception {
        Path out = Files.createTempDirectory("pairs-step2").resolve("run");
        RunParameters params = RunParameters.parse(new String[]{
                repoRoot().resolve("data/test-input.txt").toString(), out.toString(),
                "--local-aggregation", String.valueOf(localAggregation),
                "--input-format", "text", "--reducers", "2"});
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, PairsDriver.IMPLEMENTATION);
        String stats = params.layout().statsDir();
        assertTrue(StepRunner.run(PairsCountStep.create(conf, params), PairsCountStep.STEP_NAME, stats));
        Job groups = PairsGroupStatsStep.create(conf, params);
        assertTrue(StepRunner.run(groups, PairsGroupStatsStep.STEP_NAME, stats));

        // Output lines: "part TAB r TAB N_r TAB T_r".
        for (String line : OutputFiles.readLines(Paths.get(PairsGroupStatsStep.outputDir(params)))) {
            String[] f = line.split("\t");
            assertEquals(4, f.length, "bad line (is toString using a real TAB?): " + line);
            actual.put(f[0] + "\t" + f[1], new long[]{Long.parseLong(f[2]), Long.parseLong(f[3])});
        }
        return groups;
    }

    private static void assertSameGroups(Map<String, long[]> expected, Map<String, long[]> actual) {
        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, long[]> e : expected.entrySet()) {
            assertEquals(e.getValue()[0], actual.get(e.getKey())[0], "N_r of group " + e.getKey());
            assertEquals(e.getValue()[1], actual.get(e.getKey())[1], "T_r of group " + e.getKey());
        }
    }

    @Test
    void computesEveryGroupWithoutLocalAggregation() throws Exception {
        Map<String, long[]> actual = new TreeMap<>();
        Job job = runSteps1And2(false, actual);
        assertSameGroups(expectedGroups(), actual);
        assertEquals(0, job.getCounters().findCounter(TaskCounter.COMBINE_OUTPUT_RECORDS).getValue());
    }

    @Test
    void localAggregationGivesTheSameGroups() throws Exception {
        Map<String, long[]> actual = new TreeMap<>();
        runSteps1And2(true, actual);
        assertSameGroups(expectedGroups(), actual);
    }
}
