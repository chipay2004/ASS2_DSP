package dsp.a2.stripes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dsp.a2.common.OutputLine;
import dsp.a2.common.RunParameters;
import dsp.a2.common.StopWords;
import dsp.a2.common.hadoop.CommonCounters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import dsp.a2.common.tools.ReferenceEstimator;
import java.nio.file.Paths;
import org.apache.hadoop.mapreduce.Job;
import org.junit.jupiter.api.Test;
import dsp.a2.common.hadoop.OutputSortKey;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.io.NullWritable;
import org.apache.hadoop.io.SequenceFile;

class StripesProbStepTest {

    static Map<String, Double> readStep3Output(Configuration conf, Path dir) throws IOException {
        Map<String, Double> result = new HashMap<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir, "part-*")) {
            for (Path file : files) {
                try (SequenceFile.Reader reader = new SequenceFile.Reader(conf,
                        SequenceFile.Reader.file(new org.apache.hadoop.fs.Path(file.toUri())))) {
                    OutputSortKey key = new OutputSortKey();
                    while (reader.next(key, NullWritable.get())) {
                        String trigram = key.w1() + " " + key.w2() + " " + key.w3();
                        if (result.put(trigram, key.probability()) != null) {
                            throw new AssertionError("trigram appears twice: " + trigram);
                        }
                    }
                }
            }
        }
        return result;
    }

        private static void runStepsAndCompare(boolean localAggregation) throws Exception {
        Path input = StripesCountStepTest.repoRoot().resolve("data/test-input.txt");
        Path outputBase = Files.createTempDirectory("stripes-step3").resolve("run");

        RunParameters params = new RunParameters(input.toString(), outputBase.toString(),
                localAggregation, RunParameters.InputFormat.TEXT, 2, null);
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, StripesDriver.IMPLEMENTATION);

        Job countJob = StripesCountStep.createJob(conf, params);
        assertTrue(countJob.waitForCompletion(false), "step 1 job failed");
        long n = CommonCounters.value(countJob.getCounters(), CommonCounters.N_INSTANCES);
        JobSetup.setCorpusN(conf, n);

        Job rStatsJob = StripesRStatsStep.createJob(conf, params);
        assertTrue(rStatsJob.waitForCompletion(false), "step 2 job failed");
        Job probJob = StripesProbStep.createJob(conf, params);
        assertTrue(probJob.waitForCompletion(false), "step 3 job failed");

        Map<String, Double> expected = new HashMap<>();
        for (OutputLine line : ReferenceEstimator.fromLines(
                Files.readAllLines(input), StopWords.loadDefault())) {
            expected.put(line.trigram(), line.probability());
        }
        Map<String, Double> actual = readStep3Output(conf,
                Paths.get(params.layout().stepDir(3, "prob")));

        assertEquals(expected.keySet(), actual.keySet());
        for (Map.Entry<String, Double> e : expected.entrySet()) {
            assertEquals(e.getValue(), actual.get(e.getKey()),
                    Math.abs(e.getValue()) * 1e-9, "probability of " + e.getKey());
        }
    }

    @Test
    void step3WithLocalAggregation() throws Exception {
        runStepsAndCompare(true);
    }

    @Test
    void step3WithoutLocalAggregation() throws Exception {
        runStepsAndCompare(false);
    }
}