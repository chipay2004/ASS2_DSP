# Stripes – Statistics Report

## 1. Run conditions

| | With local aggregation | Without local aggregation |
|---|---|---|
| Run id | 20261214-1420-la-full | 20261214-1710-nola-full |
| S3 output | `s3://dsp2-amit8f-stripes/stripes/20261214-1420-la-full/output/final` | `s3://dsp2-amit8f-stripes/stripes/20261214-1710-nola-full/output/final` |
| Git commit of the jar | 2c9748a | 2c9748a |
| EMR release / instances | emr-7.12.0, 3 × m5.xlarge (1 master + 2 core) | emr-7.12.0, 3 × m5.xlarge |
| `--reducers` | 8 | 8 |
| Stop-word list | `data/stopwords.txt` @ 874f0fe (official 318-word list) | same |
| Total wall time | 4 h 44 min of job time (4 h 31 min in step 1), about 4 h 50 min with cluster start | 3 h 24 min of job time (3 h 11 min in step 1) |

## 2. Input filtering (step 1 counters – must be identical in all four runs, Pairs and Stripes)

| Counter (`CommonCounters`) | Value |
|---|---|
| INPUT_LINES | 12,368,376,963 |
| MALFORMED | 0 |
| WRONG_ARITY | 1,868,195,127 |
| STOP_WORD_FILTERED | 8,870,966,562 |
| KEPT_ROWS (part 0 / part 1) | 1,629,215,274 (814,609,583 / 814,605,691) |
| **N = N_INSTANCES** (part 0 / part 1) | 13,418,288,682 (6,711,044,676 / 6,707,244,006) |
| Output trigrams (final step `reduce_output_records`) | 34,818,404 |

Check: KEPT_ROWS + STOP_WORD_FILTERED + WRONG_ARITY + MALFORMED = INPUT_LINES.

## 3. Mapper → reducer traffic per step

Required by the assignment: **records sent from mappers to reducers** (`reduce_input_records`),
**their size** (`map_output_materialized_bytes`, map-output compression off), **number of different keys**
(`reduce_input_groups`).

### 3.1 With local aggregation

| Impl | Step | Local agg. | OK | Time (s) | Map output records (before agg.) | Map output bytes (before agg.) | Combine output records | **Records sent to reducers** | **Size sent (bytes)** | **Distinct keys** |
|---|---|---|---|---|---|---|---|---|---|---|
| stripes | step1-count | true | true | 16265.5 | 1629215274 | 30848519641 | 25715623 | 25715623 | 671645800 | 9962078 |
| stripes | step2-rstats | true | true | 61.6 | 19924156 | 345321422 | 16 | 16 | 2111415 | 2 |
| stripes | step3-prob | true | true | 63.8 | 34818404 | 0 | 0 | 0 | 0 | 0 |
| stripes | step4-sort | true | true | 626.1 | 34818404 | 855676410 | 0 | 34818404 | 925313338 | 34818404 |

### 3.2 Without local aggregation

| Impl | Step | Local agg. | OK | Time (s) | Map output records (before agg.) | Map output bytes (before agg.) | Combine output records | **Records sent to reducers** | **Size sent (bytes)** | **Distinct keys** |
|---|---|---|---|---|---|---|---|---|---|---|
| stripes | step1-count | false | true | 11453.9 | 1629215274 | 30848519641 | 0 | 1629215274 | 34107037693 | 9962078 |
| stripes | step2-rstats | false | true | 91.8 | 19924156 | 345321422 | 0 | 19924156 | 385513410 | 2 |
| stripes | step3-prob | false | true | 65.0 | 34818404 | 0 | 0 | 0 | 0 | 0 |
| stripes | step4-sort | false | true | 632.0 | 34818404 | 855676410 | 0 | 34818404 | 925313338 | 34818404 |

### 3.3 Totals

| | Records sent | Bytes sent | Distinct keys | Time |
|---|---|---|---|---|
| With local aggregation | 60,534,043 | 1,599,070,553 | 44,780,484 | 17,017 s (4 h 44 min) |
| Without local aggregation | 1,683,957,834 | 35,417,864,441 | 44,780,484 | 12,243 s (3 h 24 min) |
| Reduction by local aggregation | 96.4 % | 95.5 % | – | −39 % (local aggregation was slower) |

## 4. Memory assumptions and their justification

The assignment allows the Stripes reducer to keep the Hsum table (r → N_r, T_r) in memory, and forbids a table
that maps r to its list of n-grams. We never build such a table. Per step, this is everything we hold in memory:

**Step 1 (count).** A reducer merges all stripes of ONE bigram key "w1 w2" into one table w3 → (c0, c1) and writes it out. Memory is bounded by the largest stripe, which is the number of distinct words that can follow a single bigram. That number is limited by the vocabulary, not by the corpus size, and one entry is about 40 bytes, so even a bigram followed by 100,000 distinct words needs about 4 MB. The combiner holds the same kind of table per mapper.

**Step 2 (rstats).** The mapper builds two small tables per stripe (one entry per distinct r in that stripe).
Only two keys exist ("0" for part 0 and "1" for part 1); each reducer merges its tables into one table
r → (N_r, T_r). It has one row per distinct count r. Distinct r in part 0 / part 1: 35,808 / 35,802 (measured from the step 2 output, including r = 0). Counts follow a heavy-tailed distribution, so each table has about 36 thousand rows, a tiny fraction of the 34.8 million trigrams.

**Step 3 (prob).** Each mapper loads both Hsum tables in `setup` (35,808 + 35,802 rows, about 1.4 MB per table and about 3 MB together) and then streams the stripes one record at a time. This is the allowed assumption.

**Step 4 (sort).** Nothing is kept: the shuffle sorts on disk and the single reducer streams the sorted keys to the output.
A container on m5.xlarge has several GB of memory, so the largest structure we hold (a stripe or an Hsum table) is smaller than that by orders of magnitude.

## 5. Discussion

**Where local aggregation helps.** Step 1: the mappers emit 1,629,215,274 records (30.8 GB). The combiner merges
stripes of the same `w1 w2` inside each mapper, so only 25,715,623 records (0.67 GB) are shuffled, which is 98.4%
fewer records and 98.0% fewer bytes than the 34.1 GB shuffled without it. Step 2: 19,924,156 records (385 MB)
become 16 records (2.1 MB). Step 3 is map-only, so nothing is sent in either mode. Step 4 cannot be helped: every
key (a trigram) is unique, so both runs send the same 34,818,404 records (925 MB). With local aggregation that is
58% of all bytes sent and 57% of all records sent.

**Skew.** Step 2 has only two keys ("0" and "1"), so at most two reducers could work; we use one, and it receives
16 records with local aggregation and 19.9M without. Step 1 groups by bigram, so frequent bigrams have large
stripes; we did not measure the largest stripe.

**Redundant pairs avoided.** One record per `w1 w2` and mapper instead of one per trigram; two table records per
stripe in Step 2, not one per trigram; no marginal records, because Deleted Estimation needs no conditional
denominator; Hsum is read once in `setup` of Step 3, so the join needs no shuffle; Step 4 writes exactly one
record per trigram.

**Time and cost.** Step 1 dominates: 95.6% of the time with local aggregation and 93.6% without. Cost follows the
cluster's running time. Unexpectedly, the run without local aggregation was faster (3 h 24 min against 4 h 44 min).
We did not profile it, so the cause is a hypothesis: merging stripes in the combiner costs CPU and memory in the
mappers (many small TreeMaps are built and merged on every spill), and on this cluster that cost was larger than
the time saved by shuffling 34 GB less over the cluster network. The two final outputs are byte-identical.
