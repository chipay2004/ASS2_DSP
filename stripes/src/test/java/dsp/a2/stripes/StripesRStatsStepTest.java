package dsp.a2.stripes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dsp.a2.common.RunParameters;
import dsp.a2.common.hadoop.JobSetup;
import dsp.a2.common.hadoop.LocalHadoop;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.apache.hadoop.conf.Configuration;
import org.apache.hadoop.mapreduce.Job;
import org.apache.hadoop.mapreduce.TaskCounter;
import org.junit.jupiter.api.Test;
import java.util.Map;
import java.util.TreeMap;


class StripesRStatsStepTest {

    /** The slow, simple way: from the expected stripes of step 1, build the tables of part 0 and part 1. */
    static Map<String, String> expectedRStats(Map<String, StripeWritable> pairStripes) {
        StripeWritable part0 = new StripeWritable();
        StripeWritable part1 = new StripeWritable();
        for (StripeWritable stripe : pairStripes.values()) {
            for (Map.Entry<String, long[]> cell : stripe.entries()) {
                long r0 = cell.getValue()[0];
                long r1 = cell.getValue()[1];
                part0.add(Long.toString(r0), 1, r1);
                part1.add(Long.toString(r1), 1, r0);
            }
        }
        Map<String, String> result = new TreeMap<>();
        result.put("0", part0.toString());
        result.put("1", part1.toString());
        return result;
    }

        private static void runStepsAndCompare(boolean localAggregation) throws Exception {
        Path input = StripesCountStepTest.repoRoot().resolve("data/test-input.txt");
        Path outputBase = Files.createTempDirectory("stripes-step2").resolve("run");

        RunParameters params = new RunParameters(input.toString(), outputBase.toString(),
                localAggregation, RunParameters.InputFormat.TEXT, 2, null);
        Configuration conf = LocalHadoop.conf();
        JobSetup.apply(conf, params, StripesDriver.IMPLEMENTATION);

        Job countJob = StripesCountStep.createJob(conf, params);
        assertTrue(countJob.waitForCompletion(false), "step 1 job failed");
        Job rStatsJob = StripesRStatsStep.createJob(conf, params);
        assertTrue(rStatsJob.waitForCompletion(false), "step 2 job failed");

        Map<String, StripeWritable> expectedStripes = StripesCountStepTest.expectedStripes(input);
        Map<String, String> expected = expectedRStats(expectedStripes);
        Map<String, String> actual = StripesCountStepTest.readStep1Output(conf,
                Paths.get(params.layout().stepDir(2, "rstats")));
        assertEquals(expected, actual);

        long mapOutput = rStatsJob.getCounters().findCounter(TaskCounter.MAP_OUTPUT_RECORDS).getValue();
        assertEquals(2L * expectedStripes.size(), mapOutput, "step 2 must emit 2 tables per word pair");

        long combined = rStatsJob.getCounters().findCounter(TaskCounter.COMBINE_OUTPUT_RECORDS).getValue();
        if (localAggregation) {
            assertTrue(combined > 0, "local aggregation is on but the combiner did not run");
        } else {
            assertEquals(0, combined, "local aggregation is off but a combiner ran");
        }
    }

    @Test
    void step2WithLocalAggregation() throws Exception {
        runStepsAndCompare(true);
    }

    @Test
    void step2WithoutLocalAggregation() throws Exception {
        runStepsAndCompare(false);
    }
}