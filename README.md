# Assignment 2 – Knowledge-base for Word Prediction (Deleted Estimation on Amazon EMR)

Two MapReduce implementations – **Pairs** and **Stripes** – that compute, for every trigram `w1 w2 w3` of the
Google Books English 3-gram corpus, its Deleted Estimation probability, sorted by `w1 w2` ascending and by
probability descending.

> **Status:** the Stripes implementation is complete and tested (see "Stripes: implementation notes" below).
> The Pairs implementation is added by Partner A (see `docs/PAIRS_TASKS.md`). Results of the full runs:
> see "Results" at the end.

| | Name | Username | ID |
|---|---|---|---|
| Partner A (Pairs) | TODO | TODO | TODO |
| Partner B (Stripes) | TODO | TODO | TODO |

## Repository layout

```text
assignment2/
├── pom.xml                  root POM: modules + ALL versions (Java 11 bytecode, Hadoop 3.4.1, AWS SDK v2, JUnit 5)
├── common/                  shared code, independent of Pairs/Stripes
│   └── src/main/java/dsp/a2/common/
│       ├── NGramRecord, NGramParser, StopWords, CorpusFilter, CorpusSplitter   input handling
│       ├── DeletedEstimation                                                    the formula
│       ├── OutputLine, OutputLayout, RunParameters, ConfigKeys                  shared formats / contract
│       ├── hadoop/   JobSetup, CommonCounters, StepRunner, JobStats, OutputSortKey, LocalHadoop, TextToSequenceFile
│       └── tools/    ReferenceEstimator, CompareOutputs, TopCompletions, StatsTable, OutputFiles
├── pairs/                   Partner A – PairsDriver (skeleton) + acceptance test (disabled until implemented)
├── stripes/                 Partner B – Stripes implementation (4 steps) + acceptance test
├── emr-launcher/            submits one EMR run (dry-run by default); depends only on the AWS SDK
├── config/                  emr.properties.example (copy to emr.properties – git-ignored)
├── data/                    stopwords.txt, test-input.txt, expected/test-input.expected.tsv
├── scripts/                 build, local run, compare, upload, launch, fetch, stats/analysis helpers
├── docs/                    SHARED_CONTRACT, PAIRS_TASKS, STRIPES_TASKS, GIT_WORKFLOW, OPEN_QUESTIONS
└── reports/                 statistics and analysis templates for both implementations
```

Module dependencies (no other edges exist):

```text
pairs ──► common ◄── stripes          emr-launcher (stand-alone, AWS SDK only)
```

`pairs` and `stripes` never depend on each other; `ModuleIndependenceTest` in each module fails if that changes.

## Prerequisites

- JDK 17 (any JDK 11+ works; bytecode targets Java 11, EMR 7.x runs Java 17)
- Maven 3.9+
- For EMR only: AWS CLI v2 with credentials configured (`aws configure` / AWS Academy session) – never in the repo
- Optional: a local Hadoop 3.4.x installation (not needed for tests – they run Hadoop in-process)
- Windows: use WSL or Git Bash for `scripts/*.sh`

## Build and test

```bash
mvn clean verify                 # everything
scripts/build.sh pairs           # = mvn -pl pairs -am clean verify     (common + pairs only)
scripts/build.sh stripes         # = mvn -pl stripes -am clean verify   (common + stripes only)
scripts/build.sh launcher        # emr-launcher only
```

Artifacts: `common/target/common.jar`, `pairs/target/pairs-job.jar`, `stripes/target/stripes-job.jar`
(job jars contain common + stop words; Hadoop is `provided`), `emr-launcher/target/emr-launcher.jar`.

Tests:
- `common`: unit tests for parsing, stop words, splitting, the formula (including the assignment's example),
  output format/order, run parameters, statistics, tools, and a real LocalJobRunner job over text and SequenceFile input.
- `pairs` / `stripes`: command-line and module-independence tests; `*AcceptanceTest` runs the driver on
  `data/test-input.txt` and compares with the expected output (for Stripes, with and without local aggregation).

## Running locally

```bash
# In-process (no Hadoop installation): the acceptance tests run the whole job on the test input
scripts/build.sh stripes

# With a local Hadoop installation:
scripts/run-local.sh pairs true            # output in local-runs/, compared with the expected output

# Expected output for the test input (in-memory reference; small files only):
scripts/make-expected.sh
```

Driver command line (identical for both implementations):

```text
hadoop jar <impl>-job.jar <main-class> <input> <outputBase> --local-aggregation true|false
           [--input-format sequence|text] [--reducers N] [--stopwords PATH]
```

## Running on Amazon EMR

```bash
cp config/emr.properties.example config/emr.properties     # set s3.bucket (and review instance settings)
scripts/build.sh pairs && scripts/build.sh launcher
RUN=20261201-1830-la-full
scripts/upload-jar.sh pairs $RUN
scripts/launch-emr.sh pairs $RUN true                       # DRY RUN: prints the request, creates nothing
scripts/launch-emr.sh pairs $RUN true --submit              # starts the cluster (costs money)
scripts/fetch-results.sh pairs $RUN                         # downloads _stats/ (add --final for the output)
scripts/stats-table.sh results/pairs/$RUN/_stats            # Markdown table for the report
grep -m5 "^New York " results/pairs/$RUN/final/part-r-00000     # analysis (top5.sh is for small files only)
```

Cheap smoke test first: `scripts/upload-test-input.sh`, then launch with
`--input s3://<bucket>/shared/test-input.txt --input-format text --instance-count 1`.

S3 layout per run: `s3://<bucket>/<impl>/<runId>/{jar,output/{final,_stats,step*},logs}`. The cluster
terminates by itself after its single step. Always check the EMR console afterwards and delete intermediate data.

## Stripes: implementation notes

`StripesDriver` runs four MapReduce jobs in a row. Each trigram has two counts: `c0` (its count in part 0 of the
corpus) and `c1` (its count in part 1). A trigram goes to part 0 or 1 by a hash of "w1 w2 w3" and its year, so the
split is deterministic. A line is dropped before any counting if any of its three words is a stop word.

1. **Count** (`StripesCountStep`). The mapper emits the key `w1 w2` with a stripe `{w3 -> (c0, c1)}`, where the
   match count is added to the cell of the trigram's part. It also counts the kept trigrams in the counter
   `N_INSTANCES`, which becomes N in the formula. The reducer merges the stripes of one `w1 w2` by adding cells.
   With local aggregation on, the same reducer class also runs as a combiner.
2. **R-statistics** (`StripesRStatsStep`). For each stripe the mapper builds two small tables, one per part. In the
   table of a part, row r holds N_r (how many trigrams have count r in that part) and T_r (their total count in
   the other part). A trigram missing from one part has count 0 there, so it also counts in row 0 of that part's
   table. The tables go out under the keys "0" and "1", and a single reducer merges them.
3. **Probability** (`StripesProbStep`, map-only). `setup` loads both r-tables from Step 2 into memory (a map-side
   join). For each trigram the mapper looks up its rows with r0 = c0 and r1 = c1 and writes the Deleted Estimation
   probability (T_r0^01 + T_r1^10) / (N * (N_r0^0 + N_r1^1)).
4. **Sort** (`StripesSortStep`). The key contains w1, w2, w3 and the probability, and its sort order is w1 w2
   ascending, then probability descending. One reducer writes the lines `w1 w2 w3 <TAB> probability`.

Memory assumptions: the Step 1 reducer holds one stripe (the distinct followers of one `w1 w2`, about 40 bytes per
follower). Steps 2 and 3 hold the r-tables, which have one row per distinct count r (far fewer rows than trigrams).
Nowhere do we keep a table from r to a list of trigrams. Step 4 keeps nothing in memory.

Local aggregation: "on" runs the merge class as a combiner. "off" runs no combiner at all.

Differences from the suggested setup: Hadoop 3.4.1 on EMR 7.12.0 with m5.xlarge instead of Hadoop 2.6.0 and
m4.large. The job jar has no `Main-Class` because the launcher passes the main class itself.

## Results (Stripes)

Full-corpus runs on EMR (emr-7.12.0, 3 × m5.xlarge, `--reducers 8`, jar built from commit `2c9748a`):

| Run | Local aggregation | Output |
|---|---|---|
| `20261214-1420-la-full` | on | `s3://dsp2-amit8f-stripes/stripes/20261214-1420-la-full/output/final` ([download](https://dsp2-amit8f-stripes.s3.amazonaws.com/stripes/20261214-1420-la-full/output/final/part-r-00000)) |
| `20261214-1710-nola-full` | off | `s3://dsp2-amit8f-stripes/stripes/20261214-1710-nola-full/output/final` ([download](https://dsp2-amit8f-stripes.s3.amazonaws.com/stripes/20261214-1710-nola-full/output/final/part-r-00000)) |
The two `final` folders are publicly readable (about 1.1 GB each); the rest of the bucket is private.

The final output is one text file, `part-r-00000` (about 1.1 GB, 34,818,404 lines). Each line is
`w1 w2 w3 <TAB> probability`, sorted by `w1 w2` ascending and by probability descending. The two runs give byte-identical files (checked with `cmp`), so local aggregation does not change the result.

The reports are `reports/stripes-statistics.md` (records, bytes and keys sent to the reducers per step, with and
without local aggregation) and `reports/stripes-analysis.md` (ten word pairs, top-5 next words, judgment).

To read the output of a pair, use the sorted order directly (`scripts/top5.sh` is meant for small files only):
`grep -m5 "^Los Angeles " part-r-00000`.

## Documentation

| File | Content |
|---|---|
| `docs/SHARED_CONTRACT.md` | input/output formats, filtering, corpus split, formula variables, naming, parameters, S3 paths, statistics, fair-comparison rules, correctness checks |
| `docs/PAIRS_TASKS.md` | Partner A: what exists, what to implement, memory rules, order of work, done criteria |
| `docs/STRIPES_TASKS.md` | Partner B: same, plus merging reports, final README and packaging |
| `docs/GIT_WORKFLOW.md` | branches `feature/pairs` / `feature/stripes`, ownership, merging |
| `docs/OPEN_QUESTIONS.md` | ambiguous requirements and the decisions taken |

## Submission (finalized by Partner B)

Zip with all sources (no jars), the output or a link to it on S3, the statistics and analysis reports, and this
README completed with names, IDs, how to run, and notes on the MapReduce steps of both implementations.
