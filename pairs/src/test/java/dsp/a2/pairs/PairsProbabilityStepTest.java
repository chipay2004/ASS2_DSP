package dsp.a2.pairs;

import dsp.a2.common.OutputLine;
import dsp.a2.common.RunParameters;
import dsp.a2.common.StopWords;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import dsp.a2.common.hadoop.StepRunner;
import dsp.a2.common.tools.OutputFiles;
import dsp.a2.common.tools.ReferenceEstimator;
import org.apache.hadoop.conf.Configuration;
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
 * Runs steps 1-4 for real (LocalJobRunner, 2 reducers) on data/test-input.txt and checks that every
 * trigram's probability is exactly the one of the shared in-memory reference (ReferenceEstimator).
 */
class PairsProbabilityStepTest {

    private static Path repoRoot() {
        return Paths.get(System.getProperty("repo.root", "..")).toAbsolutePath().normalize();
    }

    @Test
    void probabilitiesEqualTheReference() throws Exception {
        Path out = Files.createTempDirectory("pairs-step4").resolve("run");
        RunParameters params = RunParameters.parse(new String[]{
                repoRoot().resolve("data/test-input.txt").toString(), out.toString(),
                "--local-aggregation", "true", "--input-format", "text", "--reducers", "2"});
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, PairsDriver.IMPLEMENTATION);
        String stats = params.layout().statsDir();

        Job count = PairsCountStep.create(conf, params);
        assertTrue(StepRunner.run(count, PairsCountStep.STEP_NAME, stats));
        JobSetup.setCorpusN(conf, CommonCounters.value(count.getCounters(), CommonCounters.N_INSTANCES));
        assertTrue(StepRunner.run(PairsGroupStatsStep.create(conf, params), PairsGroupStatsStep.STEP_NAME, stats));
        assertTrue(StepRunner.run(PairsJoinStep.create(conf, params), PairsJoinStep.STEP_NAME, stats));
        assertTrue(StepRunner.run(PairsProbabilityStep.create(conf, params), PairsProbabilityStep.STEP_NAME, stats));

        // Expected: the reference implementation on the same input.
        List<String> input = Files.readAllLines(repoRoot().resolve("data/test-input.txt"), StandardCharsets.UTF_8);
        Map<String, Double> expected = new TreeMap<>();
        for (OutputLine l : ReferenceEstimator.fromLines(input, StopWords.loadDefault())) {
            expected.put(l.trigram(), l.probability());
        }

        // Actual: "w1 w2 w3 TAB probability".
        Map<String, Double> actual = new TreeMap<>();
        for (String line : OutputFiles.readLines(Paths.get(PairsProbabilityStep.outputDir(params)))) {
            String[] f = line.split("\t");
            assertEquals(2, f.length, "bad line: " + line);
            actual.put(f[0], Double.parseDouble(f[1]));
        }

        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, Double> e : expected.entrySet()) {
            // Same formula, same integer inputs -> exactly the same double.
            assertEquals(e.getValue(), actual.get(e.getKey()), "probability of " + e.getKey());
        }
    }
}
