# Analysis Report (Pairs and Stripes)

The assignment asks for 10 "interesting" word pairs, the five most likely next words for each, and a judgment whether
the system reached a reasonable decision. Pairs 1–5 were analyzed by the Pairs partner (also in
`reports/pairs-analysis.md`), pairs 6–10 by the Stripes partner (also in `reports/stripes-analysis.md`).

Source of the tables: the final output of the full run. The Pairs and Stripes outputs are byte-identical (sha256
`a5e9b2f3074f0d9ab8f4c6aaaa687a93396274eee9ffafef4f586c812b728a96`, 34,818,404 lines; see `reports/statistics.md`),
so every table holds for both implementations.
- Pairs 1–5: Pairs run `20261215-1500-la-full`.
- Pairs 6–10: Stripes run `20261214-1420-la-full`
  (`https://dsp2-amit8f-stripes.s3.amazonaws.com/stripes/20261214-1420-la-full/output/final/part-r-00000`).

Three properties of the data explain most of what follows:

- **The corpus is case sensitive** and so is our system (only the stop-word matching ignores case). "New York" and
  "new york" are different pairs; for names the capitalized form carries almost all occurrences
  (P(New York :) ≈ 6.0e-04, but P(new york city) ≈ 3.2e-08). "Los Angeles" in lowercase has a single completion at
  P = 4.1e-09. We therefore use the natural case of each pair.
- **Punctuation marks are tokens** in the Google N-gram data and the assignment's rules filter only stop words, so a
  pair is very often followed by ".", ":", ";" or "(", and punctuation frequently ranks first. Statistically this is
  correct; for word prediction it is less useful.
- **The probabilities are P(w1 w2 w3) of the whole trigram** (deleted estimation), not P(w3 | w1 w2), so they are
  small numbers. Only their order within one pair matters for prediction.

## Pair 1: "New York" (Pairs partner)

| # | w3 | P(New York w3) |
|---|----|------|
| 1 | : | 5.9554110732e-04 |
| 2 | . | 1.5339925595e-04 |
| 3 | City | 1.1881619466e-04 |
| 4 | Times | 7.6998380679e-05 |
| 5 | State | 2.9064622862e-05 |

Judgment: **reasonable.** The three words are exactly the expected completions (New York City, New York Times,
New York State). ":" and "." come first because "New York" very often ends a bibliographic reference
("New York: Macmillan, 1995") or a sentence, a real pattern of a corpus of books.

## Pair 2: "United States" (Pairs partner)

| # | w3 | P(United States w3) |
|---|----|------|
| 1 | . | 2.2237858126e-04 |
| 2 | v | 2.2812745146e-05 |
| 3 | ( | 2.1689911948e-05 |
| 4 | ; | 1.7344052250e-05 |
| 5 | : | 1.2362865633e-05 |

Judgment: **partly reasonable.** "v" is a meaningful find: it comes from legal citations ("United States v. Nixon"),
very frequent in American books. Otherwise punctuation dominates, because "United States" is usually the end of a
phrase; the first content words come right after these five (6th "Government", 8th "Department", 9th "Army", then
"Supreme" and "Senate").

## Pair 3: "World War" (Pairs partner)

| # | w3 | P(World War w3) |
|---|----|------|
| 1 | II | 9.3086013396e-05 |
| 2 | . | 1.1247708525e-05 |
| 3 | ( | 1.1457496827e-06 |
| 4 | 1 | 1.1233921372e-06 |
| 5 | n | 9.7601864965e-07 |

Judgment: **reasonable.** "II" is by far the most likely completion, about 8 times more probable than the next one.
"I" does not appear because it is in the stop-word list ("i"), so "World War I" was filtered out; this is a side
effect of case-insensitive stop-word matching. "1" and "n" are OCR / tokenization artefacts ("World War 1",
"World War n").

## Pair 4: "high school" (Pairs partner)

| # | w3 | P(high school w3) |
|---|----|------|
| 1 | . | 1.7060521310e-05 |
| 2 | students | 8.1414256757e-06 |
| 3 | graduates | 2.8592319713e-06 |
| 4 | education | 2.4820850201e-06 |
| 5 | teachers | 1.9187618190e-06 |

Judgment: **reasonable.** Apart from the period, the completions are all natural and correctly ordered (students
before graduates, education and teachers).

## Pair 5: "real estate" (Pairs partner)

| # | w3 | P(real estate w3) |
|---|----|------|
| 1 | . | 6.1267872490e-06 |
| 2 | business | 1.3320625620e-06 |
| 3 | agent | 1.3075885022e-06 |
| 4 | broker | 9.9549100715e-07 |
| 5 | ; | 8.2648393270e-07 |

Judgment: **reasonable.** business, agent and broker are the typical completions; "business" and "agent" are almost
equally likely.

## Pair 6: "Supreme Court" (Stripes partner)

Why interesting: a frequent two-word institution name with a typical vocabulary of legal verbs and nouns.

| # | w3 | P(Supreme Court w3) |
|---|----|------|
| 1 | . | 1.0765e-05 |
| 2 | decision | 3.0139e-06 |
| 3 | held | 2.3671e-06 |
| 4 | decisions | 1.9764e-06 |
| 5 | ruled | 1.7165e-06 |

Judgment: **reasonable.** Besides the sentence end, the completions are the words one expects after "Supreme Court"
(decision, held, ruled). The lowercase pair "supreme court" is a much rarer form in the corpus and gives a different
list (".", shall, ";", held, justice, with P between 1.2e-06 and 1.2e-07), which shows the effect of case.

## Pair 7: "Prime Minister" (Stripes partner)

Why interesting: the natural next words are mostly stop words, so it shows what stop-word removal does.

| # | w3 | P(Prime Minister w3) |
|---|----|------|
| 1 | . | 3.0891e-06 |
| 2 | Churchill | 4.7980e-07 |
| 3 | ( | 3.3326e-07 |
| 4 | Winston | 2.8308e-07 |
| 5 | ) | 2.6193e-07 |

Judgment: **partly reasonable.** "Churchill" and "Winston" are correct and reflect the corpus (books, with many about
the Second World War). The punctuation entries are correct counts but weak predictions. Frequent continuations such
as "of" or "was" were removed as stop words, so they can never be predicted.

## Pair 8: "human rights" (Stripes partner)

Why interesting: a topical phrase with a clear semantic neighborhood.

| # | w3 | P(human rights w3) |
|---|----|------|
| 1 | . | 4.1479e-06 |
| 2 | violations | 1.4129e-06 |
| 3 | abuses | 8.8979e-07 |
| 4 | organizations | 3.8059e-07 |
| 5 | groups | 3.5865e-07 |

Judgment: **reasonable**, the best result of the five. All four words are what the phrase is used with (violations,
abuses, organizations, groups).

## Pair 9: "civil war" (Stripes partner)

Why interesting: a phrase that often ends a clause or is followed by an event verb.

| # | w3 | P(civil war w3) |
|---|----|------|
| 1 | . | 7.9561e-06 |
| 2 | ; | 8.1698e-07 |
| 3 | broke | 4.7749e-07 |
| 4 | ( | 3.1447e-07 |
| 5 | — | 2.5550e-07 |

Judgment: **reasonable.** "broke" is the correct word ("the civil war broke out"; "out" is a stop word and is
removed, so it never appears as a continuation). The other places are punctuation.

## Pair 10: "Los Angeles" (Stripes partner)

Why interesting: a capitalized proper noun; the lowercase form "los angeles" almost never occurs (only ".", with
P = 4.1e-09), which shows that the corpus is case sensitive.

| # | w3 | P(Los Angeles w3) |
|---|----|------|
| 1 | . | 1.5690e-05 |
| 2 | Times | 9.0703e-06 |
| 3 | : | 7.8964e-06 |
| 4 | County | 5.5677e-06 |
| 5 | ( | 1.9055e-06 |

Judgment: **reasonable.** "Times" (the newspaper) and "County" are the two real words that follow "Los Angeles" most
often. The values are the highest of the Stripes-partner pairs, in line with the frequency of the phrase.

## Summary

- **Where the system works well:** frequent trigrams with a clear semantic neighborhood ("human rights", "high
  school", "Los Angeles", "Supreme Court", "New York") get sensible top completions, ordered by probability. Of the
  ten pairs, eight are judged reasonable and two partly reasonable ("United States", "Prime Minister").
- **The weakness is the token set, not the estimation:** punctuation is ranked with words, and stop-word removal
  deletes useful trigrams ("World War I" is gone because "i" is a stop word; "of", "was" and "out" can never follow
  "Prime Minister" or "civil war"). For real word prediction one would also filter punctuation tokens and use a
  smaller, case-sensitive stop list.
- **Case sensitivity:** lowercase and capitalized forms are separate keys, so a pair has to be looked up in its
  natural case ("Los Angeles", not "los angeles").
- **Corpus bias:** the data are books, so completions reflect their topics (bibliographic "New York:", legal
  "United States v.", "Prime Minister Churchill").
- **Deleted estimation:** these are frequent trigrams, where the estimate is close to the relative frequency. Its
  effect is strongest for rare trigrams (r = 0 or 1 in a part), which get the average held-out count of their
  group instead of their own noisy count. Manning and Schütze note that it tends to underestimate trigrams seen only
  once and to overestimate unseen ones, so very rare completions in these lists should be read with care.
- **Pairs and Stripes give identical results** (same counters, same 34,818,404 lines, same sha256 for both implementations Stripes with and without local aggregation), so the analysis applies to both.