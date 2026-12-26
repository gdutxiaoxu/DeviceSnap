#!/bin/bash
# Run locally, using an existing verifier JAR and installed IDEs.
set -euo pipefail
cd "$(dirname "$0")/.."
source scripts/ide-home.sh
: "${VERIFIER_JAR:?Set VERIFIER_JAR to the absolute path of the JetBrains Plugin Verifier CLI JAR}"
if [[ $# -eq 0 ]]; then set -- "$IDE_HOME"; fi
archive="$PWD/build/$(cat build/plugin-archive.txt)"
reports=$(mktemp -d "$PWD/build/verification.XXXXXX")
printf 'Reports: %s\n' "$reports"
cd "$reports"
"$IDE_HOME/jbr/Contents/Home/bin/java" -Xmx3g -jar "$VERIFIER_JAR" check-plugin "$archive" "$@" \
  -offline -verification-reports-dir "$reports"
python3 - "$#" <<'PY'
from pathlib import Path
import sys
files = list(Path('.').glob('*/plugins/io.github.gdutxiaoxu.devicesnap/*/verification-verdict.txt'))
if len(files) != int(sys.argv[1]):
    sys.exit("Missing IDE verification report")
for file in files:
    verdict = file.read_text().strip()
    print(file.parts[0], verdict)
    if verdict != 'Compatible':
        sys.exit("Review the verifier findings before release")
PY
