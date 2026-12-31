"""Nebula: writes app/src/main/assets/app_categories.txt, the package names
Smart folders knows by app category (data/BundledCategories.kt), from
Lawnchair's lists.

    python -I nebula/app-categories.py <lawnchair checkout>/flowerpot/playstore

Each file there is a Play Store category with one package name a line
(Apache License 2.0). They are merged into Nebula's own categories, whose
names below are SmartCategory's keys.
"""
import pathlib
import re
import sys

# The commit of github.com/LawnchairLauncher/lawnchair the lists are from.
SOURCE = "f394a120101089aee745c6cab4e16e76e2e72ea6"

# Only what is clearly one of Nebula's few broad categories. An app of any
# other kind (food, books, weather, personalization, ...) is in none.
# COMMUNICATION is left out for mixing messengers with browsers and tools.
MERGED = {
    "Games": ["GAME"],
    "Entertainment": ["ENTERTAINMENT", "VIDEO_PLAYERS", "MUSIC_AND_AUDIO"],
    "Photos": ["PHOTOGRAPHY"],
    "Social": ["SOCIAL"],
    "News": ["NEWS_AND_MAGAZINES"],
    "Travel": ["MAPS_AND_NAVIGATION", "TRAVEL_AND_LOCAL", "AUTO_AND_VEHICLES"],
    "Productivity": ["PRODUCTIVITY", "BUSINESS"],
    "Finance": ["FINANCE"],
    "Shopping": ["SHOPPING"],
    "Health": ["HEALTH_AND_FITNESS", "MEDICAL"],
    "Tools": ["TOOLS"],
}

HEADER = f"""\
# App categories by package name, one [category] after another.
# From the flowerpot lists of Lawnchair (github.com/LawnchairLauncher/lawnchair,
# commit {SOURCE[:12]}), Copyright (c) 2024, Lawnchair, licensed under the Apache
# License, Version 2.0 (app_categories_license.txt). Changed for Nebula: some of
# its Play Store categories, merged into fewer, sorted and put in one file.
# Written by nebula/app-categories.py; don't edit it here.
"""

PACKAGE = re.compile(r"[A-Za-z]\w*(\.\w+)+", re.ASCII)


def main() -> None:
    source = pathlib.Path(sys.argv[1])
    target = pathlib.Path(__file__).parent.parent / "app/src/main/assets/app_categories.txt"
    out = [HEADER]
    for category, files in MERGED.items():
        names = {line.strip() for f in files for line in (source / f).read_text("utf-8").splitlines()}
        packages = sorted(n for n in names if PACKAGE.fullmatch(n))
        print(f"{category}: {len(packages)}")
        out.append("\n".join([f"[{category}]", *packages]) + "\n")
    target.write_text("".join(out), "utf-8", newline="\n")


if __name__ == "__main__":
    main()
