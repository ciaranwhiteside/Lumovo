#!/usr/bin/env bash
# Merges SmartTube's newest numbered release (tags such as 33.07) into the current branch. Pushes nothing.
# Run it by hand to see and fix a clash: the merge is then left open.
# Exit code: 0 = merged or nothing new, 1 = needs a person. Explained in $REPORT.
set -euo pipefail

UPSTREAM="${UPSTREAM:-https://github.com/yuliskov/SmartTube}"
REPORT="${REPORT:-/dev/stderr}"
OUTPUT="${GITHUB_OUTPUT:-/dev/null}"
cd "$(git rev-parse --show-toplevel)"

tags=$(git ls-remote --tags --refs "$UPSTREAM")
tag=$(sed 's|.*refs/tags/||' <<< "$tags" | grep -E '^[0-9]+\.[0-9]+$' | sort -V | tail -n 1)
echo "tag=$tag" >> "$OUTPUT"
git fetch --quiet --no-tags "$UPSTREAM" "refs/tags/$tag"

if git merge-base --is-ancestor FETCH_HEAD HEAD; then
    echo "Already has SmartTube $tag"
    exit 0
fi

if ! git diff --quiet --ignore-submodules HEAD; then
    echo "There are uncommitted changes" >&2
    exit 1
fi

git merge --no-commit --no-ff FETCH_HEAD || true
git rev-parse --quiet --verify MERGE_HEAD > /dev/null # fails if the merge couldn't start

# The fork has its own automation
git rm -rqf --ignore-unmatch .github/workflows
git checkout HEAD -- .github/workflows
# Or committing everything by hand would put the old versions back
git submodule update --init --recursive

clashes=$(git diff --name-only --diff-filter=U)
if [ -n "$clashes" ]; then
    {
        echo "SmartTube $tag changes the same lines as this fork in:"
        echo
        sed 's/.*/- `&`/' <<< "$clashes"
    } >> "$REPORT"
    exit 1
fi

git commit --quiet -m "Update to SmartTube $tag${GITHUB_ACTIONS:+ [skip ci]}"
echo "merged=true" >> "$OUTPUT"
echo "Merged SmartTube $tag"
