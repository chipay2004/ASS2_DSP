package dsp.a2.pairs;

import dsp.a2.common.CorpusFilter;
import dsp.a2.common.RunParameters;
import dsp.a2.common.StopWords;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import dsp.a2.common.hadoop.StepRunner;
import dsp.a2.common.tools.OutputFiles;
import org.apache.hadoop.conf.Configuration;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs steps 1-3 for real (LocalJobRunner, 3 reducers) on data/test-input.txt and checks that every
 * trigram got exactly two lines, "w1 w2 w3 TAB part TAB N_r TAB T_r", with the statistics of its group
 * in each part – computed here without Hadoop.
 */
class PairsJoinStepTest {

    private static Path repoRoot() {
        return Paths.get(System.getProperty("repo.root", "..")).toAbsolutePath().normalize();
    }

    /** Expected output lines, sorted, computed without Hadoop. */
    private static List<String> expectedLines() throws Exception {
        List<String> lines = Files.readAllLines(repoRoot().resolve("data/test-input.txt"), StandardCharsets.UTF_8);
        CorpusFilter filter = CorpusFilter.forTrigrams(StopWords.loadDefault());
        Map<String, long[]> counts = new TreeMap<>();
        for (String line : lines) {
            CorpusFilter.Outcome o = filter.apply(line);
            if (o.isKept()) {
                counts.computeIfAbsent(o.record().ngramText(), k -> new long[2])[o.part()] += o.record().matchCount();
            }
        }
        Map<String, long[]> groups = new TreeMap<>();   // "part TAB r" -> {N, T}
        for (long[] c : counts.values()) {
            long[] g0 = groups.computeIfAbsent("0\t" + c[0], k -> new long[2]);
            g0[0] += 1;
            g0[1] += c[1];
            long[] g1 = groups.computeIfAbsent("1\t" + c[1], k -> new long[2]);
            g1[0] += 1;
            g1[1] += c[0];
        }
        List<String> expected = new ArrayList<>();
        for (Map.Entry<String, long[]> e : counts.entrySet()) {
            for (int part = 0; part < 2; part++) {
                long[] g = groups.get(part + "\t" + e.getValue()[part]);
                expected.add(e.getKey() + "\t" + part + "\t" + g[0] + "\t" + g[1]);
            }
        }
        Collections.sort(expected);
        return expected;
    }

    @Test
    void everyTrigramGetsTheStatisticsOfBothItsGroups() throws Exception {
        Path out = Files.createTempDirectory("pairs-step3").resolve("run");
        RunParameters params = RunParameters.parse(new String[]{
                repoRoot().resolve("data/test-input.txt").toString(), out.toString(),
                "--local-aggregation", "true", "--input-format", "text", "--reducers", "3"});
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, PairsDriver.IMPLEMENTATION);
        String stats = params.layout().statsDir();
        assertTrue(StepRunner.run(PairsCountStep.create(conf, params), PairsCountStep.STEP_NAME, stats));
        assertTrue(StepRunner.run(PairsGroupStatsStep.create(conf, params), PairsGroupStatsStep.STEP_NAME, stats));
        assertTrue(StepRunner.run(PairsJoinStep.create(conf, params), PairsJoinStep.STEP_NAME, stats));

        List<String> actual = new ArrayList<>(OutputFiles.readLines(Paths.get(PairsJoinStep.outputDir(params))));
        Collections.sort(actual);
        assertEquals(expectedLines(), actual);
    }
}
