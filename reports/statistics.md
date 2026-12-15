# Statistics Report (Pairs and Stripes)

All numbers come from Hadoop's counters, written by `StepRunner` to `<outputBase>/_stats/` and tables produced with
`scripts/stats-table.sh`. Definitions: docs/SHARED_CONTRACT.md §9. Details per implementation:
`reports/pairs-statistics.md` and `reports/stripes-statistics.md`.

## 1. Run conditions

| | Pairs, local agg. | Pairs, no local agg. | Stripes, local agg. | Stripes, no local agg. |
|---|---|---|---|---|
| Run id | `20261215-1500-la-full` | `20261215-1505-nola-full` | `20261214-1420-la-full` | `20261214-1710-nola-full` |
| S3 output | `s3://dsp-a2-yanir/pairs/20261215-1500-la-full/output/final` | `s3://dsp-a2-yanir/pairs/20261215-1505-nola-full/output/final` | `s3://dsp2-amit8f-stripes/stripes/20261214-1420-la-full/output/final` | `s3://dsp2-amit8f-stripes/stripes/20261214-1710-nola-full/output/final` |
| Git commit of the jar | `37d57d4` | `37d57d4` | `2c9748a` | `2c9748a` |
| EMR release / instances | emr-7.12.0, 3 × m5.xlarge, us-east-1 | same | same | same |
| `--reducers` | 8 | 8 | 8 | 8 |
| Input | full eng-us-all 3-gram corpus (SequenceFile) | same | same | same |
| Stop-word list | `data/stopwords.txt` (official list, 318 words) | same | same | same |
| Jobs per run | 5 | 5 | 4 | 4 |
| Total job time | 11,862 s (3 h 18 min) | 12,088 s (3 h 21 min) | 17,017 s (4 h 44 min) | 12,243 s (3 h 24 min) |

The two Pairs runs ran in parallel, each on its own cluster. The two Stripes runs were started 3 hours apart
(14:20 and 17:10) and also ran on separate clusters.

## 2. Input filtering (step 1 counters, identical in all four runs)

| Counter (`CommonCounters`) | Value |
|---|---|
| INPUT_LINES | 12,368,376,963 |
| MALFORMED | 0 |
| WRONG_ARITY | 1,868,195,127 |
| STOP_WORD_FILTERED | 8,870,966,562 |
| KEPT_ROWS (part 0 / part 1) | 1,629,215,274 (814,609,583 / 814,605,691) |
| **N = N_INSTANCES** (part 0 / part 1) | 13,418,288,682 (6,711,044,676 / 6,707,244,006) |
| Groups (part, r) = rows of the two r-tables | 71,610 (Stripes: 35,808 + 35,802) |
| Output trigrams | 34,818,404 |

KEPT_ROWS + STOP_WORD_FILTERED + WRONG_ARITY + MALFORMED = INPUT_LINES, and the two parts add up to the totals. The
split is almost exactly 50/50. Both implementations produce the same counters, and the Pairs count of groups after
step 2 equals the total number of rows of the two Stripes r-tables.

## 3. Mapper → reducer traffic

Required by the assignment: **records sent from mappers to reducers** (`reduce_input_records`), **their size**
(`map_output_materialized_bytes`, map-output compression off), **number of different keys** (`reduce_input_groups`).

### 3.1 Stripes (4 steps)

With local aggregation (combiner):

| Step | Time (s) | Map output records | Map output bytes | **Records sent** | **Bytes sent** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 16,265.5 | 1,629,215,274 | 30,848,519,641 | 25,715,623 | 671,645,800 | 9,962,078 |
| step2-rstats | 61.6 | 19,924,156 | 345,321,422 | 16 | 2,111,415 | 2 |
| step3-prob (map only) | 63.8 | 34,818,404 | 0 | 0 | 0 | 0 |
| step4-sort | 626.1 | 34,818,404 | 855,676,410 | 34,818,404 | 925,313,338 | 34,818,404 |

Without local aggregation:

| Step | Time (s) | Map output records | Map output bytes | **Records sent** | **Bytes sent** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 11,453.9 | 1,629,215,274 | 30,848,519,641 | 1,629,215,274 | 34,107,037,693 | 9,962,078 |
| step2-rstats | 91.8 | 19,924,156 | 345,321,422 | 19,924,156 | 385,513,410 | 2 |
| step3-prob (map only) | 65.0 | 34,818,404 | 0 | 0 | 0 | 0 |
| step4-sort | 632.0 | 34,818,404 | 855,676,410 | 34,818,404 | 925,313,338 | 34,818,404 |

### 3.2 Pairs (5 steps)

With local aggregation (combiner):

| Step | Time (s) | Map output records | Map output bytes | **Records sent** | **Bytes sent** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 10,693.9 | 1,629,215,274 | 52,015,461,226 | 34,818,651 | 1,203,956,352 | 34,818,404 |
| step2-groups | 114.0 | 69,636,808 | 1,479,455,315 | 373,478 | 9,378,122 | 71,610 |
| step3-join | 210.1 | 69,708,418 | 2,270,209,758 | 69,708,418 | 2,409,627,746 | 71,610 |
| step4-probability | 297.1 | 69,636,808 | 2,358,161,784 | 69,636,808 | 2,497,437,320 | 34,818,404 |
| step5-sort | 547.2 | 34,818,404 | 855,676,410 | 34,818,404 | 925,314,370 | 34,818,404 |

Without local aggregation:

| Step | Time (s) | Map output records | Map output bytes | **Records sent** | **Bytes sent** | **Distinct keys** |
|---|---|---|---|---|---|---|
| step1-count | 10,931.8 | 1,629,215,274 | 52,015,461,226 | 1,629,215,274 | 55,273,979,278 | 34,818,404 |
| step2-groups | 144.1 | 69,636,808 | 1,479,455,315 | 69,636,808 | 1,618,729,699 | 71,610 |
| step3-join | 200.0 | 69,708,418 | 2,270,209,758 | 69,708,418 | 2,409,627,746 | 71,610 |
| step4-probability | 281.1 | 69,636,808 | 2,358,161,784 | 69,636,808 | 2,497,437,320 | 34,818,404 |
| step5-sort | 530.8 | 34,818,404 | 855,676,410 | 34,818,404 | 925,314,370 | 34,818,404 |

### 3.3 Totals and comparison

| Implementation | Local agg. | Records sent | Bytes sent | Distinct keys | Time |
|---|---|---|---|---|---|
| Pairs | yes | 209,355,759 | 7,045,713,910 (7.0 GB) | 104,598,432 | 11,862 s |
| Pairs | no | 1,873,015,712 | 62,725,088,413 (62.7 GB) | 104,598,432 | 12,088 s |
| Stripes | yes | 60,534,043 | 1,599,070,553 (1.6 GB) | 44,780,484 | 17,017 s |
| Stripes | no | 1,683,957,834 | 35,417,864,441 (35.4 GB) | 44,780,484 | 12,243 s |

Reduction by local aggregation:

| | Records sent | Bytes sent | Time |
|---|---|---|---|
| Pairs | 88.8 % | 88.8 % | 1.9 % faster |
| Stripes | 96.4 % | 95.5 % | 39 % slower (17,017 s against 12,243 s) |

Stripes against Pairs: with local aggregation Stripes sends 3.5 times fewer records and 4.4 times fewer bytes; without
it, 1.1 times fewer records and 1.8 times fewer bytes. The number of distinct keys is the same with and without local
aggregation (it depends on the algorithm, not on the combiner).

## 4. Memory assumptions and their justification

**Pairs** may not assume anything about the available memory. Every mapper, combiner and reducer keeps O(1) state,
independent of the size of the corpus:

| Step | Mapper keeps | Reducer keeps |
|---|---|---|
| 1 count | the stop-word list (318 words, constant) | two running sums (r0, r1); the values are streamed |
| 2 groups | nothing | two running sums (N_r, T_r) |
| 3 join | nothing | N_r and T_r of the current group only |
| 4 probability | nothing | N (one number, read in `setup`) and the four statistics of the current trigram |
| 5 sort | nothing | nothing |

The join of step 3 is a reduce-side join with secondary sort: key `JoinKey(part, r, tag)`, tag 0 for the group's
statistics and 1 for a trigram; the sort order puts tag 0 first in every group; `JoinPartitioner` and
`JoinGroupingComparator` use only (part, r). No table r → list of n-grams is built.

**Stripes** may hold the table Hsum (r → N_r, T_r) in memory, and never builds a table r → list of n-grams:

- Step 1: a reducer merges all stripes of one bigram `w1 w2` into one table w3 → (c0, c1); memory is bounded by the
  largest stripe (the distinct followers of one bigram, about 40 bytes each, so 100,000 followers need about 4 MB).
- Step 2: the mapper builds two small tables per stripe, one reducer merges them; each table has one row per distinct
  count r: 35,808 rows (part 0) and 35,802 rows (part 1), about 1.4 MB each.
- Step 3: each mapper loads both tables in `setup` (about 3 MB) and then streams the stripes.
- Step 4: nothing is kept; the shuffle sorts on disk.

The Stripes assumption is allowed by the assignment and removes the join: it is what lets Stripes do step 3 without
sending any record.

## 5. Discussion

**Why Stripes sends fewer records and bytes.** (1) Step 1 groups by bigram, so it has 9.96 million keys, against
34.8 million trigram keys in Pairs. (2) The join: Pairs has to join every trigram with the statistics of its group
without holding the table, which costs two extra jobs that each shuffle about 70 million records (steps 3 and 4, 2.4
and 2.5 GB). Stripes does the join in the mapper from a 3 MB table, so its step 3 sends nothing. (3) The Pairs
mapper emits one record per trigram with a larger payload (52 GB map output against 31 GB for Stripes in step 1).

**What local aggregation does.** It cuts the shuffle of step 1 by about 98% in both implementations (Pairs: 1.63
billion records become 34.8 million; Stripes: 1.63 billion become 25.7 million) and of step 2 by 99.5% to almost
100%. Steps that join, compute per trigram or sort cannot be aggregated: step 4 of Stripes and steps 3 to 5 of Pairs
send the same data in both runs.

**Time is not proportional to traffic.** In Pairs the combiner only adds two numbers, so it is free: 9 times less
shuffled data changes the total time by only 1.9%, because step 1 (about 90% of the run) is dominated by reading and
decompressing the 122 GB LZO input from S3, not by the shuffle. In Stripes the run with local aggregation was 39%
slower. The cause was not profiled; the likely one is that the Stripes combiner merges whole maps (many small
`TreeMap` objects are built and merged at every spill), which costs CPU and memory in the mappers and was more
expensive than the time saved on a fast cluster network. Without the combiner Stripes (12,243 s) runs about as fast as
Pairs (12,088 s), although it shuffles 35 GB in step 1 against 55 GB in Pairs.

**Skew.** Pairs: in step 3 the key (part, r = 1) holds the largest group and goes to one reducer (still O(1) memory);
in step 5 the range partitioner sends every w1 that does not start with a lowercase letter to reducer 0, so
`part-r-00000` holds 63% of the output. Stripes: step 2 has only two keys and runs with one reducer (16 records with
local aggregation, 19.9 million without); step 4 uses one reducer, which gives the global order but no parallelism
in the sort (it took about 10 minutes of the run). Stripes step 1 groups by bigram, so frequent bigrams have large
stripes; the largest one was not measured.

**Redundant key-value pairs avoided.** Stop-word, malformed and non-trigram rows are dropped in the first mapper and
never sent; N is a counter, not a record; Stripes sends one record per bigram and mapper instead of one per trigram,
and two table records per stripe in step 2; Pairs step 2 does not send the trigram text; every trigram is written
once in the final step.

**Time and cost.** Step 1 dominates: about 90% of the Pairs run and 94 to 96% of the Stripes run. Cost follows the
running time of the 3-node cluster, so the cheapest runs were Pairs with local aggregation (3 h 18 min) and Stripes
without it (3 h 24 min).

## 6. Correctness check

The final outputs of all four runs, concatenated in order (`cat part-r-* | sha256sum`), give the same hash:

```
a5e9b2f3074f0d9ab8f4c6aaaa687a93396274eee9ffafef4f586c812b728a96   (34,818,404 lines)
```

Pairs writes several part files and Stripes one, which does not matter after concatenation. So Pairs and Stripes,
with and without local aggregation, produce the same output down to the byte. The Stripes outputs were also compared
directly with `cmp`.