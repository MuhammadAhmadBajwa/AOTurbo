#!/usr/bin/env bash
# Rebuilds app/src/main/res/font/google_sans_flex.ttf from the original variable font.
#
# Usage: scripts/build-font.sh <GoogleSansFlex[ROND,opsz,slnt,wdth,wght].ttf>
# Needs: python3 with fonttools (python3 -m pip install fonttools)
#
# The original is in https://github.com/google/fonts under ofl/googlesansflex, licensed under the
# SIL Open Font License 1.1 (app/src/main/assets/licenses/google-sans-flex-OFL.txt).
# What changes: only the weight stays adjustable (400 to 750), the letters are half round (ROND 50),
# and only Latin letters stay. Android fills in every other script with its own fonts.
set -euo pipefail

SOURCE="${1:?Usage: scripts/build-font.sh <original variable font>}"
REPO_ROOT="$(git rev-parse --show-toplevel)"
TARGET="${REPO_ROOT}/app/src/main/res/font/google_sans_flex.ttf"
WORK_DIR="$(mktemp -d)"
trap 'rm -rf -- "${WORK_DIR}"' EXIT

fonttools varLib.instancer "${SOURCE}" opsz=18 wdth=100 slnt=0 ROND=50 wght=400:750 \
  -o "${WORK_DIR}/fixed-axes.ttf" --quiet

pyftsubset "${WORK_DIR}/fixed-axes.ttf" \
  --unicodes="U+0000-00FF,U+0100-024F,U+0259,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0300-0304,U+0306-030C,U+0323,U+0329,U+1E00-1EFF,U+2000-200F,U+2010-2027,U+202F-203A,U+2044,U+2060,U+2070-2079,U+2080-2089,U+20A0-20C0,U+2113,U+2116,U+2122,U+2190-2193,U+2212,U+2215,U+221E,U+2248,U+2260,U+2264-2265" \
  --layout-features='*' --no-hinting --name-IDs='*' --notdef-outline \
  --output-file="${WORK_DIR}/latin.ttf"

# The original has no hyphen that keeps "Wi-Fi" on one line (U+2011). It gets the normal hyphen's shape.
python3 - "${WORK_DIR}/latin.ttf" "${TARGET}" <<'PYTHON'
import sys
from fontTools.ttLib import TTFont

font = TTFont(sys.argv[1])
for table in font["cmap"].tables:
    if table.isUnicode() and 0x2D in table.cmap:
        table.cmap[0x2011] = table.cmap[0x2D]
font.save(sys.argv[2])
PYTHON

echo "Wrote ${TARGET#"${REPO_ROOT}/"}"
