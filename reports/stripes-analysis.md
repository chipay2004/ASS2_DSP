# Stripes – Analysis Report

The assignment asks for 10 "interesting" word pairs and their top-5 next words, with a judgment whether the system
reached a reasonable decision. Partner B (Stripes) analyzes pairs 6–10 (docs/SHARED_CONTRACT.md §12).

Run used: `20261214-1420-la-full` (`s3://dsp2-amit8f-stripes/stripes/20261214-1420-la-full/output/final`)

How the tables were produced: the final output is sorted by `w1 w2` ascending and probability descending, so the
top 5 of a pair are the first five lines that start with it:
`grep -m5 "^<w1> <w2> " results/stripes/<runId>/final/part-r-00000`.
(`scripts/top5.sh` loads the whole file into memory and runs out of heap on the full output; use it on small files only.)

Two properties of the data matter for every pair below:
- The corpus is case-sensitive: "Los Angeles" and "los angeles" are different keys.
- The values are the Deleted Estimation probabilities of the whole trigram (not conditional probabilities), so they
  are small (about 1e-6). They are only meaningful for comparing completions of the same `w1 w2`.

## Pair 6: "Supreme Court"

Why interesting: a frequent two-word institution name with a typical vocabulary of legal verbs and nouns.

| # | w3 | P(w1 w2 w3) |
|---|----|------|
| 1 | `.` | 1.0765e-05 |
| 2 | decision | 3.0139e-06 |
| 3 | held | 2.3671e-06 |
| 4 | decisions | 1.9764e-06 |
| 5 | ruled | 1.7165e-06 |

Judgment: reasonable. Besides the sentence end, the completions are the words one expects after "Supreme Court"
(decision, held, ruled). The lowercase pair "supreme court" is a much rarer form in the corpus and gives a
different list (`.`, shall, `;`, held, justice, with P between 1.2e-06 and 1.2e-07), which shows the effect of case.

## Pair 7: "Prime Minister"

Why interesting: the natural next words are mostly stop words, so it shows what stop-word removal does.

| # | w3 | P(w1 w2 w3) |
|---|----|------|
| 1 | `.` | 3.0891e-06 |
| 2 | Churchill | 4.7980e-07 |
| 3 | `(` | 3.3326e-07 |
| 4 | Winston | 2.8308e-07 |
| 5 | `)` | 2.6193e-07 |

Judgment: partly reasonable. "Churchill" and "Winston" are correct and reflect the corpus (books, with many
about the Second World War). The punctuation entries are correct counts but weak predictions. Frequent
continuations such as "of" or "was" were removed as stop words, so they can never be predicted.

## Pair 8: "human rights"

Why interesting: a topical phrase with a clear semantic neighborhood.

| # | w3 | P(w1 w2 w3) |
|---|----|------|
| 1 | `.` | 4.1479e-06 |
| 2 | violations | 1.4129e-06 |
| 3 | abuses | 8.8979e-07 |
| 4 | organizations | 3.8059e-07 |
| 5 | groups | 3.5865e-07 |

Judgment: reasonable, the best result of the five. All four words are what the phrase is used with
(violations, abuses, organizations, groups).

## Pair 9: "civil war"

Why interesting: a phrase that often ends a clause or is followed by an event verb.

| # | w3 | P(w1 w2 w3) |
|---|----|------|
| 1 | `.` | 7.9561e-06 |
| 2 | `;` | 8.1698e-07 |
| 3 | broke | 4.7749e-07 |
| 4 | `(` | 3.1447e-07 |
| 5 | `—` | 2.5550e-07 |

Judgment: reasonable. "broke" is the correct word ("the civil war broke out"; "out" is a stop word and is
removed, so it never appears as a continuation). The other places are punctuation.

## Pair 10: "Los Angeles"

Why interesting: a capitalized proper noun; the lowercase form "los angeles" almost never occurs
(only `.`, with P = 4.1e-09), which shows that the corpus is case-sensitive.

| # | w3 | P(w1 w2 w3) |
|---|----|------|
| 1 | `.` | 1.5690e-05 |
| 2 | Times | 9.0703e-06 |
| 3 | `:` | 7.8964e-06 |
| 4 | County | 5.5677e-06 |
| 5 | `(` | 1.9055e-06 |

Judgment: reasonable. "Times" (the newspaper) and "County" are the two real words that follow "Los Angeles"
most often. The values are the highest of all five pairs, in line with the frequency of the phrase.

## Summary

- **Where it works well:** frequent trigrams with a clear semantic neighborhood ("human rights", "Los Angeles",
  "Supreme Court") get sensible top completions, ordered by probability.
- **Stop-word removal:** the assignment removes every trigram that contains a stop word. This removes the most
  common continuations ("of", "was", "out"), so punctuation tokens (`.`, `;`, `(`, `)`, `—`) fill many top
  places. Punctuation is not in the stop-word list and is kept.
- **Case sensitivity:** the corpus is case-sensitive, so lowercase and capitalized forms are separate keys.
- **Corpus bias:** the data are books, so completions reflect their topics (for example "Prime Minister
  Churchill").
- **Deleted Estimation:** it smooths by the count r of a trigram in each half of the corpus. Manning and
  Schütze note that it tends to underestimate trigrams seen only once and overestimate unseen ones, so very
  rare completions in these lists should be read with care.
- **Pairs vs. Stripes:** TODO (the probabilities of both implementations must be identical; to be filled after
  the comparison of the two final outputs).