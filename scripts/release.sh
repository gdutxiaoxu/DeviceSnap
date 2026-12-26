#!/bin/bash
# Run from a clean, pushed main branch. --check never writes to GitHub.
set -euo pipefail
cd "$(dirname "$0")/.."
version=${1:-}
mode=${2:-}
if [[ ! $version =~ ^[0-9]+\.[0-9]+\.[0-9]+$ || ( -n $mode && $mode != --check ) || $# -gt 2 ]]; then
  echo "Usage: ./scripts/release.sh X.Y.Z [--check]" >&2
  exit 2
fi
repo=gdutxiaoxu/DeviceSnap
tag="v$version"
archive="DeviceSnap-$version.zip"
fail() { echo "$*" >&2; exit 1; }
[[ -z $(git status --porcelain) ]] || fail "Commit your changes first."
commit=$(git rev-parse HEAD)
grep -Fq "<version>$version</version>" src/main/resources/META-INF/plugin.xml || fail "Check plugin.xml version."
if [[ $mode != --check ]]; then
  [[ $(git branch --show-current) == main ]] || fail "Switch to main."
  [[ $(gh api "repos/$repo/commits/main" --jq .sha) == "$commit" ]] || fail "Sync main with GitHub first."
  if git rev-parse -q --verify "refs/tags/$tag" >/dev/null || gh release view "$tag" -R "$repo" >/dev/null 2>&1; then
    fail "Tag or release already exists. Check GitHub before continuing."
  fi
fi

# Build only committed files and leave any previously submitted ZIP untouched.
mkdir -p build
out=$(mktemp -d "$PWD/build/release-$version.XXXXXX")
echo "Release workspace: $out"
git archive "$commit" | tar -x -C "$out"
(
  cd "$out"
  awk -v version="$version" '/^## / {active = ($2 == version && $3 != "(unreleased)"); next} active {print}' CHANGELOG.md > notes.md
  grep -q '[^[:space:]]' notes.md || fail "Add a dated changelog entry for $version."
  ./build.sh test
  python3 scripts/check-package.py
  cd build
  shasum -a 256 "$archive" > SHA256SUMS.txt
  shasum -a 256 -c SHA256SUMS.txt
)
[[ $mode != --check ]] || exit 0
git tag -a "$tag" "$commit" -m "DeviceSnap $version"
git push "git@github.com:$repo.git" "refs/tags/$tag"
gh release create "$tag" -R "$repo" --draft --verify-tag --title "DeviceSnap $tag" \
  --notes-file "$out/notes.md" "$out/build/$archive" "$out/build/SHA256SUMS.txt"
echo "Review the draft and reuse $out/build/$archive for Marketplace."
