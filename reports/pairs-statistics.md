# Pairs – Statistics Report

All numbers come from Hadoop's counters, written by `StepRunner` to `<outputBase>/_stats/` and printed in the
EMR step log. Definitions: docs/SHARED_CONTRACT.md §9. Tables produced with `scripts/stats-table.sh`.

## 1. Run conditions

| | With local aggregation | Without local aggregation |
|---|---|---|
| Run id | `20261215-1500-la-full` | `20261215-1505-nola-full` |
| EMR cluster | `j-02737201TK8L8U0I9CAZ` | `j-07055431ZGGTCE564TEP` |
| S3 output | `s3://dsp-a2-yanir/pairs/20261215-1500-la-full/output/final` | `s3://dsp-a2-yanir/pairs/20261215-1505-nola-full/output/final` |
| Git commit of the jar | `37d57d4` | `37d57d4` |
| EMR release / instances | emr-7.12.0, 3 × m5.xlarge, us-east-1 | same |
| `--reducers` | 8 | 8 |
| Input | full eng-us-all 3-gram corpus (SequenceFile) | same |
| Stop-word list | `data/stopwords.txt` (official list, 318 words) | same |
| Total job time (5 steps) | 11,862 s ≈ 3 h 18 min | 12,088 s ≈ 3 h 21 min |

The two runs ran in parallel, each on its own cluster with the same configuration.

## 2. Input filtering (step 1 counters)

Identical in both Pairs runs **and** in both Stripes runs – the two implementations read, filter and split the
corpus in exactly the same way.

| Counter (`CommonCounters`) | Value |
|---|---|
| INPUT_LINES | 12,368,376,963 |
| MALFORMED | 0 |
| WRONG_ARITY | 1,868,195,127 |
| STOP_WORD_FILTERED | 8,870,966,562 |
| KEPT_ROWS (part 0 / part 1) | 1,629,215,274 (814,609,583 / 814,605,691) |
| **N = N_INSTANCES** (part 0 / part 1) | **13,418,288,682** (6,711,044,676 / 6,707,244,006) |
| Groups (part, r) after step 2 | 71,610 |
| Output trigrams (final step `reduce_output_records`) | 34,818,404 |

KEPT_ROWS + STOP_WORD_FILTERED + WRONG_ARITY + MALFORMED = INPUT_LINES, and the two parts add up to the
totals. The split is almost exactly 50/50 (difference 0.0005% in rows, 0.06% in instances).

## 3. Mapper → reducer traffic per step

Required by the assignment: **records sent from mappers to reducers** (`reduce_input_records`), **their size**
(`map_output_materialized_bytes`, map-output compression off), **number of different keys**
(`reduce_input_groups`).

### 3.1 With local aggregation

| Step | Time (s) | Map output records (before agg.) | Map output bytes (before agg.) | **Records sent to reducers** | **Size sent (bytes)** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 10,693.9 | 1,629,215,274 | 52,015,461,226 | 34,818,651 | 1,203,956,352 | 34,818,404 |
| step2-groups | 114.0 | 69,636,808 | 1,479,455,315 | 373,478 | 9,378,122 | 71,610 |
| step3-join | 210.1 | 69,708,418 | 2,270,209,758 | 69,708,418 | 2,409,627,746 | 71,610 |
| step4-probability | 297.1 | 69,636,808 | 2,358,161,784 | 69,636,808 | 2,497,437,320 | 34,818,404 |
| step5-sort | 547.2 | 34,818,404 | 855,676,410 | 34,818,404 | 925,314,370 | 34,818,404 |

### 3.2 Without local aggregation

| Step | Time (s) | Map output records | Map output bytes | **Records sent to reducers** | **Size sent (bytes)** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 10,931.8 | 1,629,215,274 | 52,015,461,226 | 1,629,215,274 | 55,273,979,278 | 34,818,404 |
| step2-groups | 144.1 | 69,636,808 | 1,479,455,315 | 69,636,808 | 1,618,729,699 | 71,610 |
| step3-join | 200.0 | 69,708,418 | 2,270,209,758 | 69,708,418 | 2,409,627,746 | 71,610 |
| step4-probability | 281.1 | 69,636,808 | 2,358,161,784 | 69,636,808 | 2,497,437,320 | 34,818,404 |
| step5-sort | 530.8 | 34,818,404 | 855,676,410 | 34,818,404 | 925,314,370 | 34,818,404 |

### 3.3 Totals (all five steps)

| | Records sent | Bytes sent | Distinct keys | Time |
|---|---|---|---|---|
| With local aggregation | 209,355,759 | 7,045,713,910 (7.0 GB) | 104,598,432 | 11,862 s |
| Without local aggregation | 1,873,015,712 | 62,725,088,413 (62.7 GB) | 104,598,432 | 12,088 s |
| Reduction by local aggregation | 88.8 % | 88.8 % | – | 1.9 % |

Per step, where a combiner exists:

| Step | Records sent: reduction | Bytes sent: reduction |
|---|---|---|
| step1-count | 97.9 % (1.63 B → 34.8 M) | 97.8 % (55.3 GB → 1.2 GB) |
| step2-groups | 99.5 % (69.6 M → 373 K) | 99.4 % (1.6 GB → 9.4 MB) |

## 4. Memory assumptions and their justification

Pairs may not assume anything about the available memory. Every mapper, combiner and reducer keeps O(1)
state, independent of the size of the corpus:

| Step | Mapper keeps | Reducer keeps |
|---|---|---|
| 1 count | the stop-word list (318 words, constant) | two running sums (r0, r1); the values are streamed |
| 2 groups | nothing | two running sums (N_r, T_r) |
| 3 join | nothing | N_r and T_r of the current group only |
| 4 probability | nothing | N (one number, read in `setup`) and the four statistics of the current trigram |
| 5 sort | nothing | nothing |

The critical step is the join (step 3): every trigram needs N_r and T_r of its two groups, but the table
r → (N_r, T_r) may not be held in memory. It is done with a **reduce-side join with secondary sort**:

- key `JoinKey(part, r, tag)` – tag 0 for the group's statistics, 1 for a trigram;
- the sort order puts tag 0 first inside every group;
- `JoinPartitioner` and `JoinGroupingComparator` use only (part, r), so the statistics and all trigrams of a
  group reach the same reducer in one `reduce()` call;
- the reducer remembers N_r, T_r from the first value and writes every following trigram immediately.

No table r → list of n-grams is ever built. N is not sent as records: it is collected with a counter in step 1
and passed to step 4 through the job configuration.

## 5. Discussion

**Local aggregation.** The combiner (the reducer class reused, since addition is associative and commutative)
cut the shuffle of step 1 by ~98%: 1.63 billion records became 34.8 million, which is almost exactly the number
of distinct trigrams (34,818,651 vs 34,818,404). The reason is that in the dataset all rows of a trigram
(one per year) are adjacent, so nearly every trigram is completely summed inside one mapper; only ~250 trigrams
were split between two input splits. Step 2 gains even more (99.5%): many trigrams share the same few groups.
Steps 3–5 cannot be aggregated locally (a join, a per-trigram computation and a sort), so their numbers are
identical in both runs.

**Time.** In spite of a 9× difference in shuffled data, the total time differs by only ~2%. Step 1 takes about
90% of the run and is dominated by reading and decompressing the 122 GB LZO-compressed input
(12.4 billion rows) from S3, not by the shuffle. With a slower network or a smaller cluster the gain from the
combiner would be larger.

**Steps 3 and 4 shuffle more than step 1 with a combiner.** Every trigram travels twice in step 3 (once per
part) and twice in step 4, i.e. ~70 million records per step – the price of not keeping the statistics table in
memory. This is the main cost of Pairs compared to Stripes.

**Skew.** In step 3 the key (part, r = 1) receives the largest group (trigrams seen once in a part); it is
processed by a single reducer, which is still O(1) memory but slower. In step 5 the range partitioner sends
every w1 that does not start with a lower-case English letter (capitals, digits, punctuation) to reducer 0, so
`part-r-00000` holds 63% of the output (742 MB of 1.17 GB). The result is correctly and globally sorted (checked
on all 34.8 M lines), but the load is not balanced; a sampling-based `TotalOrderPartitioner` would balance it.

**Redundant key-value pairs avoided.** Stop-word, malformed and non-trigram rows are dropped in the first mapper
and never sent. N is a counter, not a record. Step 2 does not send the trigram text (only 1 and the count), and
step 4 sends the trigram only as the key.
