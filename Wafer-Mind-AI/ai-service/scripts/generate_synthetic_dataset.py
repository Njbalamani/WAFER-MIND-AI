"""Generate a small synthetic wafer-image demonstration dataset.

Output images are explicitly marked synthetic and are not production data.
Usage: python scripts/generate_synthetic_dataset.py --output data/synthetic
"""
from __future__ import annotations

import argparse
import csv
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

CLASSES = ["PARTICLE", "SCRATCH", "VOID", "RESIDUE", "NONE"]


def make_image(label: str, index: int, size: int = 256) -> Image.Image:
    rng = random.Random(f"{label}-{index}")
    image = Image.new("RGB", (size, size), (18, 22, 26))
    draw = ImageDraw.Draw(image)
    margin = size // 10
    draw.ellipse((margin, margin, size - margin, size - margin), fill=(58, 62, 68), outline=(120, 140, 150))
    if label == "PARTICLE":
        for _ in range(rng.randint(8, 22)):
            x, y = rng.randint(margin + 12, size - margin - 12), rng.randint(margin + 12, size - margin - 12)
            r = rng.randint(2, 6)
            draw.ellipse((x - r, y - r, x + r, y + r), fill=(220, 225, 210))
    elif label == "SCRATCH":
        for _ in range(rng.randint(2, 5)):
            x1, y1 = rng.randint(margin, size - margin), rng.randint(margin, size - margin)
            angle = rng.uniform(0, math.pi)
            length = rng.randint(30, 85)
            x2 = x1 + math.cos(angle) * length
            y2 = y1 + math.sin(angle) * length
            draw.line((x1, y1, x2, y2), fill=(200, 205, 210), width=rng.randint(1, 3))
    elif label == "VOID":
        for _ in range(rng.randint(3, 9)):
            x, y = rng.randint(margin + 16, size - margin - 16), rng.randint(margin + 16, size - margin - 16)
            r = rng.randint(5, 15)
            draw.ellipse((x - r, y - r, x + r, y + r), fill=(10, 12, 15))
    elif label == "RESIDUE":
        for _ in range(rng.randint(4, 10)):
            x, y = rng.randint(margin + 10, size - margin - 10), rng.randint(margin + 10, size - margin - 10)
            r = rng.randint(10, 28)
            shade = rng.randint(90, 130)
            draw.ellipse((x - r, y - r, x + r, y + r), fill=(shade, shade + 15, shade + 5))
    draw.text((8, size - 20), "SYNTHETIC DEMO - NOT PRODUCTION DATA", fill=(150, 160, 170))
    return image


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--output", default="data/synthetic")
    parser.add_argument("--per-class", type=int, default=30)
    args = parser.parse_args()
    output = Path(args.output)
    output.mkdir(parents=True, exist_ok=True)
    rows = []
    for label in CLASSES:
        directory = output / label
        directory.mkdir(parents=True, exist_ok=True)
        for index in range(args.per_class):
            filename = directory / f"{label.lower()}_{index:04d}.png"
            make_image(label, index).save(filename)
            rows.append({"filename": str(filename), "label": label, "synthetic": "true"})
    with (output / "labels.csv").open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=["filename", "label", "synthetic"])
        writer.writeheader()
        writer.writerows(rows)
    print(f"Wrote {len(rows)} synthetic images to {output}")


if __name__ == "__main__":
    main()
