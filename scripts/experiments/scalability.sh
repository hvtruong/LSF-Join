#!/usr/bin/env bash

for dataset in hot_1_1k hot_1_5k hot_1 hot_1_20k; do
    for method in inverted-index lsf-join lsf-join-sparse; do
        spark-submit \
            --class lsfjoin.Main \
            --driver-memory 4G \
            --num-executors 2 \
            --executor-cores 4 \
            --executor-memory 24G \
            --conf spark.default.parallelism=64 \
            target/lsf-join-1.0.jar \
            --input "lsf-join-data/${dataset}.txt" \
            --format whitespace \
            --method "$method" \
            --threshold 0.5 \
            --r 16 --m 1 --seed 42 --beta 5
    done
done