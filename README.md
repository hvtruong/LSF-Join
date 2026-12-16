# LSF-Join: Distributed Set Similarity Join Under Skew

CS 651 — Data-Intensive Distributed Computing  
University of Waterloo — Fall 2026  
Hoang Viet Truong

## 1. Quick Start

Run the following commands from the project root on the University of Waterloo data-sci cluster.

### Prepare Datasets

```bash
python3 scripts/prepare_data.py
```

This script:

1. Generates all synthetic datasets.
2. Extracts the Wikipedia subset from HDFS.
3. Uploads all experimental datasets to the HDFS directory `lsf-join-data`.

Access to the CS 451 course dataset at /data/cs451/enwiki-20180901-adj.txt is required.

### Run Experiments

```bash
python3 scripts/run_experiments.py --partitions 64
```

Experimental results are saved in `results/`.

### Run Individual Experiments

Individual experiments can also be executed separately:

```bash
# Filtering efficiency
bash scripts/experiments/filtering.sh

# End-to-end join performance
bash scripts/experiments/end_to_end.sh

# Zipf-distributed feature skew
bash scripts/experiments/zipf_skew.sh

# Controlled hot-feature skew
bash scripts/experiments/hot_feature_skew.sh

# Scalability
bash scripts/experiments/scalability.sh
```

**Note:** Rerunning the experiments may overwrite existing results.

## 2. Overview

This project implements and evaluates LSF-Join (Locality-Sensitive Filtering Join), a randomized distributed algorithm for all-pairs set similarity join under skewed feature distributions.

The implementation uses Scala and Apache Spark RDDs. The experimental evaluation investigates correctness, filtering efficiency, runtime, recall, candidate generation, workload imbalance, and scalability.

## 3. Implemented Algorithms

- **Exact Join:** Exhaustive pairwise similarity computation used to establish ground truth.
- **Inverted-Index Join:** Candidate generation based on shared features.
- **Naive-Filter:** Exhaustive enumeration of surviving filters.
- **Fast-Filter:** Efficient filter enumeration using Gaussian elimination over GF(2).
- **LSF-Join:** Distributed similarity join using randomized filtering and recall amplification.
- **Sparse LSF-Join:** LSF-Join with local inverted indexes for efficient similarity computation within filter buckets.

## 4. Dependencies

- Scala 2.12
- Apache Spark 3.5.5
- Apache Maven
- Hadoop HDFS
- Python 3
- NumPy
- Matplotlib

The experiments are designed to run on the University of Waterloo data-sci cluster.

## 5. Datasets

### Wikipedia Hyperlink Graph

A subset of 10,000 vertices with a fixed degree of 10 is extracted from the Wikipedia adjacency graph provided in the CS 451 course data repository.

Each vertex is represented as a set of its neighboring vertices.

Source:

```text
/data/cs451/enwiki-20180901-adj.txt
```

### Zipf-Distributed Synthetic Datasets

Synthetic datasets containing 10,000 sets of 10 features sampled from a universe of 1,000 features under varying Zipf skew parameters.

### Controlled Hot-Feature Datasets

Synthetic datasets with varying prevalence of a common feature while maintaining a constant number of similar pairs.

These datasets are also used for scalability experiments with 1,000, 5,000, 10,000, and 20,000 records.

## 6. Experimental Configuration

The experiments include:

- Correctness verification
- Filtering efficiency
- End-to-end join performance
- Zipf-distributed feature skew
- Controlled hot-feature skew
- Scalability

Unless otherwise specified, the join experiments use the following parameters:

| Parameter                   | Value |
| --------------------------- | ----: |
| Similarity threshold        |   0.5 |
| Filter vector length (r)    |    16 |
| Constraints per feature (m) |     1 |
| LSF-Join repetitions        |     5 |
| Base seed                   |    42 |
| Spark default parallelism   |    64 |

Detailed experimental results and analysis are presented in the accompanying final project report.

## 7. References

- _LSF-Join: Locality Sensitive Filtering for Distributed All-Pairs Set Similarity Under Skew._
- Apache Spark Documentation: https://spark.apache.org/docs/latest/
