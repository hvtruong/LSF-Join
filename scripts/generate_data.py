import argparse
from pathlib import Path

import numpy as np


def generate_probabilities(num_nodes, skew):
    ranks = np.arange(1, num_nodes + 1, dtype=float)
    weights = ranks ** (-skew)

    return weights / weights.sum()


def sample_set(rng, num_nodes, set_size, probabilities):
    return rng.choice(
        num_nodes,
        size=set_size,
        replace=False,
        p=probabilities
    )


def perturb_set(rng, nodes, num_nodes, probabilities, overlap):
    set_size = len(nodes)
    num_keep = int(set_size * overlap)
    num_replace = set_size - num_keep

    retained = rng.choice(
        nodes,
        size=num_keep,
        replace=False
    )

    weights = probabilities.copy()
    weights[nodes] = 0

    if num_replace > 0:
        weights /= weights.sum()

        replacements = rng.choice(
            num_nodes,
            size=num_replace,
            replace=False,
            p=weights
        )

        return np.concatenate((retained, replacements))

    return retained


def generate_data(
    num_records,
    num_nodes,
    set_size,
    skew,
    group_size,
    overlap,
    seed,
    output
):
    rng = np.random.default_rng(seed)

    probabilities = generate_probabilities(num_nodes, skew)

    output = Path(output)
    output.parent.mkdir(parents=True, exist_ok=True)

    with output.open("w") as f:
        for i in range(num_records):

            if i % group_size == 0:
                base = sample_set(
                    rng,
                    num_nodes,
                    set_size,
                    probabilities
                )

                nodes = base

            else:
                nodes = perturb_set(
                    rng,
                    base,
                    num_nodes,
                    probabilities,
                    overlap
                )

            record = " ".join(map(str, sorted(nodes)))

            f.write(record + "\n")

    print(f"Output: {output}")
    print(f"Records: {num_records}")
    print(f"Nodes: {num_nodes}")
    print(f"Set size: {set_size}")
    print(f"Skew: {skew}")
    print(f"Group size: {group_size}")
    print(f"Overlap: {overlap}")
    print(f"Seed: {seed}")


def main():
    parser = argparse.ArgumentParser(
        description="Generate synthetic datasets for LSF-Join"
    )

    parser.add_argument("--num-records", type=int, default=10000)
    parser.add_argument("--num-nodes", type=int, default=1000)
    parser.add_argument("--set-size", type=int, default=10)
    parser.add_argument("--skew", type=float, default=0.0)
    parser.add_argument("--group-size", type=int, default=5)
    parser.add_argument("--overlap", type=float, default=0.8)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--output", type=str, required=True)

    args = parser.parse_args()

    generate_data(
        args.num_records,
        args.num_nodes,
        args.set_size,
        args.skew,
        args.group_size,
        args.overlap,
        args.seed,
        args.output
    )


if __name__ == "__main__":
    main()