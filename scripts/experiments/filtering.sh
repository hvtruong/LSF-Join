#!/usr/bin/env bash
set -e

for r in 8 10 12 14 16; do
    for method in naive-filter fast-filter; do
        spark-submit \
            --class lsfjoin.Main \
            --driver-memory 4G \
            --num-executors 2 \
            --executor-cores 4 \
            --executor-memory 24G \
            --conf spark.default.parallelism=64 \
            target/lsf-join-1.0.jar \
            --input lsf-join-data/enwiki-adj-d10-10k.txt \
            --format adjacency \
            --method "$method" \
            --threshold 0.5 \
            --r "$r" \
            --m 1 \
            --seed 42 \
            --beta 1
    done
done