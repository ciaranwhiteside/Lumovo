# Lumovo

[SmartTube](https://github.com/yuliskov/SmartTube) for Android TV with a different interface. Everything
underneath is SmartTube, made by yuliskov and its contributors. This is not an official SmartTube app, so
please report problems here and not there.

It installs next to SmartTube and doesn't touch its settings. It needs Android 7.1 or newer.

## How it stays up to date

Once a day, [a job](workflows/fork.yml) looks for a new SmartTube release. It merges, tests, builds and
publishes it, and the app then offers the update. If something clashes or fails, the published app stays as
it is and an issue called "SmartTube sync needs a look" is opened.

To fix a clash, in a copy of this repository:

```
bash .github/scripts/sync.sh
```

Resolve the files it lists, commit and push to `master`. That publishes a new version.

## Rules that keep the merges clean

- Put new code in new files: `ui/modern/`, `modern_*` resources, the `stlumovo` flavor.
- Change SmartTube's files as little as possible, and don't reformat, move or delete them.
- Don't rename `fork.yml`. Version numbers count its runs and have to keep rising.

[The design](../docs/superpowers/specs/2026-12-29-new-look-design.md)

## Setting up the repository (once)

1. Turn on **Actions** and **Issues**. GitHub switches both off in a new fork, and pauses daily jobs after
   60 days without activity.
2. Add the secrets `SIGNING_KEY` (the keystore as base64, key alias `lumovo`) and `SIGNING_PASSWORD`.
   Keep a copy of both: without them, nobody can update an installed app.
3. Add a deploy key with write access, and its private half as the secret `SYNC_KEY`.

## Building

```
./gradlew :smarttubetv:assembleStlumovoDebug
```

MIT licence, like SmartTube. See [LICENSE](../LICENSE). The Archivo font uses the SIL Open Font License.
