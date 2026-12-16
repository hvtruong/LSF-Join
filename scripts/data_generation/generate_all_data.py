#!/usr/bin/env python3

from pathlib import Path

from generate_data import generate_data as generate_zipf
from generate_hot_feature_data import generate_data as generate_hot

OUTPUT_DIR = Path("data/synthetic")
SEED = 42


def generate_zipf_datasets():
    for skew in [0, 0.5, 1, 1.2, 1.4, 1.6, 1.8, 2]:

        generate_zipf(
            num_records=10000,
            num_nodes=1000,
            set_size=10,
            skew=skew,
            group_size=5,
            overlap=0.8,
            seed=SEED,
            output=OUTPUT_DIR / f"skew_{skew}.txt",
        )


def generate_hot_datasets():
    for prevalence in [0, 0.25, 0.5, 0.75, 1]:

        generate_hot(
            num_records=10000,
            group_size=5,
            prevalence=prevalence,
            seed=SEED,
            output=OUTPUT_DIR / f"hot_{prevalence}.txt",
        )


def generate_scalability_datasets():
    for num_records in [1000, 5000, 20000]:

        generate_hot(
            num_records=num_records,
            group_size=5,
            prevalence=1,
            seed=SEED,
            output=OUTPUT_DIR / f"hot_1_{num_records // 1000}k.txt",
        )


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

    print("\n=== Zipf skew datasets ===")
    generate_zipf_datasets()

    print("\n=== Controlled hot-feature datasets ===")
    generate_hot_datasets()

    print("\n=== Scalability datasets ===")
    generate_scalability_datasets()

    print("\nAll synthetic datasets generated.")


if __name__ == "__main__":
    main()
