#!/usr/bin/env bash

for skew in 0 0.5 1 1.2 1.4 1.6 1.8 2; do
    for method in inverted-index lsf-join lsf-join-sparse; do
        spark-submit \
            --class lsfjoin.Main \
            --driver-memory 4G \
            --num-executors 2 \
            --executor-cores 4 \
            --executor-memory 24G \
            --conf spark.default.parallelism=64 \
            target/lsf-join-1.0.jar \
            --input "lsf-join-data/skew_${skew}.txt" \
            --format whitespace \
            --method "$method" \
            --threshold 0.5 \
            --r 16 --m 1 --seed 42 --beta 5
    done
done