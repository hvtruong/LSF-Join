#!/usr/bin/env python3

from pathlib import Path
import random

NUM_RECORDS = 10000
GROUP_SIZE = 5
SEED = 42

output_dir = Path("data/synthetic")
output_dir.mkdir(parents=True, exist_ok=True)

num_groups = NUM_RECORDS // GROUP_SIZE

groups = list(range(num_groups))
random.Random(SEED).shuffle(groups)

for prevalence in [0, 0.25, 0.5, 0.75, 1]:

    hot_groups = set(groups[: int(prevalence * num_groups)])

    output = output_dir / f"hot_{prevalence}.txt"

    with output.open("w") as f:
        for g in range(num_groups):

            shared = [f"group_{g}_{j}" for j in range(4)]

            if g in hot_groups:
                shared.append("hot")
            else:
                shared.append(f"group_{g}_4")

            for i in range(GROUP_SIZE):
                record_id = g * GROUP_SIZE + i

                unique = [f"unique_{record_id}_{j}" for j in range(5)]

                f.write(" ".join(shared + unique) + "\n")

    print(f"Generated: {output}")
