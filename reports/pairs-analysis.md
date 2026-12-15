# Pairs – Analysis Report

Pairs 1–5 of the 10 word pairs (pairs 6–10 are in reports/stripes-analysis.md). For every pair: the five most
likely next words w3 and a judgment. Tables produced with `scripts/top5.sh` on the final output of run
`20261215-1500-la-full` (`s3://dsp-a2-yanir/pairs/20261215-1500-la-full/output/final`). The Pairs and Stripes
outputs are identical, so the same tables hold for both.

Two properties of the corpus explain most of what follows:

- **The corpus is case sensitive** and so is our system (only stop-word matching ignores case). "New York" and
  "new york" are different pairs; for names the capitalised form carries almost all the occurrences
  (P(New York :) ≈ 6.0e-04 but P(new york city) ≈ 3.2e-08). We therefore use the natural case of each pair.
- **Punctuation marks are tokens** in the Google N-gram data and are not filtered by the assignment's rules
  (only stop words are). A pair is very often followed by ".", ":" or "(", so punctuation frequently ranks first.
  Statistically this is correct; for word prediction it is less useful.

The probabilities are P(w1 w2 w3) of the whole trigram (deleted estimation), not P(w3 | w1 w2), so they are small
numbers; only their order within a pair matters for prediction.

## Pair 1: "New York"

| # | w3 | P(New York w3) |
|---|----|------|
| 1 | : | 5.9554110732e-04 |
| 2 | . | 1.5339925595e-04 |
| 3 | City | 1.1881619466e-04 |
| 4 | Times | 7.6998380679e-05 |
| 5 | State | 2.9064622862e-05 |

Judgment: **reasonable.** The three words are exactly the expected completions (New York City, New York Times,
New York State). ":" and "." come first because "New York" very often ends a bibliographic reference
("New York: Macmillan, 1995") or a sentence – a real pattern of a corpus of books.

## Pair 2: "United States"

| # | w3 | P(United States w3) |
|---|----|------|
| 1 | . | 2.2237858126e-04 |
| 2 | v | 2.2812745146e-05 |
| 3 | ( | 2.1689911948e-05 |
| 4 | ; | 1.7344052250e-05 |
| 5 | : | 1.2362865633e-05 |

Judgment: **partly reasonable.** "v" is a meaningful find: it comes from legal citations
("United States v. Nixon"), very frequent in American books. Otherwise punctuation dominates, because
"United States" is usually the end of a phrase; the first content words come right after these five
(6th "Government", 8th "Department", 9th "Army", then "Supreme" and "Senate").

## Pair 3: "World War"

| # | w3 | P(World War w3) |
|---|----|------|
| 1 | II | 9.3086013396e-05 |
| 2 | . | 1.1247708525e-05 |
| 3 | ( | 1.1457496827e-06 |
| 4 | 1 | 1.1233921372e-06 |
| 5 | n | 9.7601864965e-07 |

Judgment: **reasonable.** "II" is by far the most likely completion – about 8 times more probable than the next
one. "I" does not appear because it is in the stop-word list ("i"), so "World War I" was filtered out; this is a
side effect of case-insensitive stop-word matching. "1" and "n" are OCR / tokenisation artefacts
("World War 1", "World War n").

## Pair 4: "high school"

| # | w3 | P(high school w3) |
|---|----|------|
| 1 | . | 1.7060521310e-05 |
| 2 | students | 8.1414256757e-06 |
| 3 | graduates | 2.8592319713e-06 |
| 4 | education | 2.4820850201e-06 |
| 5 | teachers | 1.9187618190e-06 |

Judgment: **reasonable.** Apart from the period, the completions are all natural and correctly ordered
(students before graduates, education and teachers).

## Pair 5: "real estate"

| # | w3 | P(real estate w3) |
|---|----|------|
| 1 | . | 6.1267872490e-06 |
| 2 | business | 1.3320625620e-06 |
| 3 | agent | 1.3075885022e-06 |
| 4 | broker | 9.9549100715e-07 |
| 5 | ; | 8.2648393270e-07 |

Judgment: **reasonable.** business, agent and broker are the typical completions; "business" and "agent" are
almost equally likely.

## Summary

For all five pairs the system ranks the expected content words high (City / Times / State, II, students,
business / agent / broker). The main weakness is not the estimation but the token set: punctuation is ranked
with words, and stop-word filtering removes useful trigrams (World War I). For real word prediction one would
also filter punctuation tokens and use a smaller, case-sensitive stop list.

Deleted estimation itself behaves well here: these are frequent trigrams, where the estimate is close to the
relative frequency. Its effect is strongest for rare trigrams (r = 0 or 1 in a part), which get the average
held-out count of their group instead of their own noisy count.

Pairs and Stripes produce identical outputs (same counters, same 34,818,404 lines; final output checksum
compared – see reports/statistics.md), so the analysis applies to both implementations.
