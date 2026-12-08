# LSF-Join: Distributed Set Similarity Join Under Skew

CS 651 — Data-Intensive Distributed Computing  
University of Waterloo — Fall 2026

## 1. Overview

This project implements and evaluates LSF-Join (Locality Sensitive Filtering Join), a distributed algorithm for finding similar pairs of sets in large datasets under skewed data distributions.

Traditional similarity join approaches, such as inverted indexing, can suffer from computational and communication bottlenecks when certain features occur significantly more frequently than others.

LSF-Join addresses this problem through randomized filtering, where similar records have a higher probability of surviving common filters. Candidate pairs are generated within these filters rather than through exhaustive pairwise comparisons.

The implementation uses Apache Spark and Scala.

## 2. Objectives

- Implement LSF-Join using Spark RDDs.
- Implement Naive-Filter and Fast-Filter.
- Evaluate the efficiency of filter enumeration using Gaussian elimination over GF(2).
- Compare LSF-Join against conventional similarity join approaches.
- Investigate the impact of data skew on computational workload and runtime.
- Evaluate the trade-off between computational efficiency and recall.

## 3. Algorithm

Given a collection of sets and a similarity threshold, the objective is to identify pairs of sets whose cosine similarity meets or exceeds the threshold.

The LSF-Join pipeline consists of the following steps:

1. Load and preprocess input records into feature sets.
2. Generate randomized filtering constraints.
3. Determine the filters survived by each record using Naive-Filter or Fast-Filter.
4. Emit records with their corresponding filter IDs.
5. Group records by filter ID.
6. Generate candidate pairs within each filter.
7. Verify candidate pairs using cosine similarity.
8. Remove duplicate pairs and return the results.

Fast-Filter formulates filter enumeration as a binary linear system and solves it using Gaussian elimination over GF(2), avoiding exhaustive enumeration of all possible filters.

## 4. Project Structure

| File | Description |
|---|---|
| `LSFJoin.scala` | Main distributed similarity join pipeline |
| `FastFilter.scala` | Efficient filter enumeration |
| `NaiveFilter.scala` | Exhaustive filter enumeration |
| `GF2Solver.scala` | Binary linear system solver |
| `Similarity.scala` | Set similarity computation |
| `InvertedIndexJoin.scala` | Inverted-index similarity join baseline |
| `ExactJoin.scala` | Exhaustive similarity join for ground truth |
| `Utils.scala` | Data preprocessing and shared utilities |
| `generate_data.py` | Synthetic dataset generation |
| `run_experiments.sh` | Experimental execution |
| `plot_results.py` | Experimental result visualization |

## 5. Datasets

### Wikipedia Sentence Dataset

Real-world textual data in which each sentence is represented as a set of unique words.

- Record: individual sentence
- Features: unique words
- Output: pairs of similar sentences

### Synthetic Dataset

Generated datasets with controlled properties:

- Number of records
- Feature universe size
- Record size
- Feature frequency distribution
- Degree of data skew

Synthetic datasets enable controlled evaluation of algorithm performance under different skew conditions.

## 6. Baselines

- **Exact Join:** Exhaustive pairwise comparison used to establish ground truth on manageable datasets.
- **Inverted-Index Join:** Candidate generation based on shared features.
- **LSF-Join with Naive-Filter:** Exhaustive filter enumeration.
- **LSF-Join with Fast-Filter:** Filter enumeration through binary linear algebra.

## 7. Evaluation Metrics

| Metric | Description |
|---|---|
| Runtime | Total execution time |
| Filter enumeration time | Time required to identify surviving filters |
| Recall | Proportion of ground-truth similar pairs successfully identified |
| Candidate comparisons | Number of pairwise similarity computations |
| Communication cost | Shuffle data volume |
| Load imbalance | Distribution of computational workload across partitions |
| Bucket size | Number of records assigned to each filter |

## 8. Experimental Plan

- Compare Naive-Filter and Fast-Filter under identical filtering constraints.
- Compare LSF-Join against inverted-index similarity join.
- Evaluate performance under increasing data skew.
- Investigate the effect of filtering parameters on runtime and recall.
- Evaluate scalability with increasing dataset sizes.

## 9. Dependencies

- Scala
- Apache Spark
- Apache Maven
- Python 3
- NumPy
- Matplotlib

## 10. Implementation Status

- [ ] Input parsing and preprocessing
- [ ] Cosine similarity computation
- [ ] Randomized constraint generation
- [ ] Naive-Filter
- [ ] GF(2) solver
- [ ] Fast-Filter
- [ ] Distributed LSF-Join
- [ ] Exact Join baseline
- [ ] Inverted-Index Join baseline
- [ ] Synthetic dataset generation
- [ ] Correctness verification
- [ ] Experimental evaluation
- [ ] Final report

## 11. References

- *LSF-Join: Locality Sensitive Filtering for Distributed All-Pairs Set Similarity Under Skew.*
- Apache Spark Documentation: https://spark.apache.org/docs/latest/