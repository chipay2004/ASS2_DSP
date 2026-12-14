# Stripes – Statistics Report

> Template. Fill every `TODO`. Tables are produced with `scripts/stats-table.sh` from the downloaded
> `_stats/` folders (`scripts/fetch-results.sh stripes <runId>`). Definitions: docs/SHARED_CONTRACT.md §9.

## 1. Run conditions

| | With local aggregation | Without local aggregation |
|---|---|---|
| Run id | TODO (e.g. 20261201-1830-la-full) | TODO (…-nola-full) |
| S3 output | `s3://TODO/stripes/<runId>/output/final` | `s3://TODO/stripes/<runId>/output/final` |
| Git commit of the jar | TODO | TODO |
| common tag | TODO (common-v1) | TODO |
| EMR release / instances | TODO (emr-7.12.0, 3 × m5.xlarge) | TODO |
| `--reducers` | TODO | TODO |
| Stop-word list | `data/stopwords.txt` @ TODO commit | same |
| Total wall time | TODO | TODO |

## 2. Input filtering (step 1 counters – must be identical in all four runs, Pairs and Stripes)

| Counter (`CommonCounters`) | Value |
|---|---|
| INPUT_LINES | TODO |
| MALFORMED | TODO |
| WRONG_ARITY | TODO |
| STOP_WORD_FILTERED | TODO |
| KEPT_ROWS (part 0 / part 1) | TODO (TODO / TODO) |
| **N = N_INSTANCES** (part 0 / part 1) | TODO (TODO / TODO) |
| Output trigrams (final step `reduce_output_records`) | TODO |

## 3. Mapper → reducer traffic per step

Required by the assignment: **records sent from mappers to reducers** (`reduce_input_records`),
**their size** (`map_output_materialized_bytes`, map-output compression off), **number of different keys**
(`reduce_input_groups`).

### 3.1 With local aggregation

TODO: paste `scripts/stats-table.sh results/stripes/<la-run>/_stats`

### 3.2 Without local aggregation

TODO: paste `scripts/stats-table.sh results/stripes/<nola-run>/_stats`

### 3.3 Totals

| | Records sent | Bytes sent | Distinct keys | Time |
|---|---|---|---|---|
| With local aggregation | TODO | TODO | TODO | TODO |
| Without local aggregation | TODO | TODO | TODO | TODO |
| Reduction by local aggregation | TODO % | TODO % | – | TODO % |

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

TODO: Which steps benefit from local aggregation and why; which do not (joins / sort). Skew (e.g. r = 1).
Redundant key-value pairs that were avoided. What dominates time and cost.
