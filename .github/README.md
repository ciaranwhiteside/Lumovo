# Lumovo

[SmartTube](https://github.com/yuliskov/SmartTube) for Android TV with a different interface. Everything
underneath is SmartTube, made by yuliskov and its contributors. This is not an official SmartTube app, so
please report problems here and not there.

It installs next to SmartTube and doesn't touch its settings. It needs Android 7.1 or newer.

## How it stays up to date

Every day [a job](workflows/fork.yml) looks for a new SmartTube release. It merges it, runs the tests, starts the
app on a TV emulator and opens a pull request that says what changed and what to look at. Merge that one and
the app offers the update. Nothing is published without you.

If both sides changed the same lines, they are put together automatically and the pull request names the files. If that
isn't possible, or something fails, an issue called "SmartTube sync needs a look" is opened.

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

1. Turn on **Actions** and **Issues**. GitHub switches both off in a new fork.
2. Add the secrets `SIGNING_KEY` (the keystore as base64, key alias `lumovo`) and `SIGNING_PASSWORD`.
   Keep a copy of both: without them, nobody can update an installed app.
3. Add a deploy key with write access, and its private half as the secret `SYNC_KEY`.
4. Settings > Actions > General: allow GitHub Actions to create pull requests.
5. Settings > General > Pull Requests: allow merge commits only. Squashing makes every later update clash.
6. To let Claude solve clashes, run `claude setup-token` and add the result as the secret
   `CLAUDE_CODE_OAUTH_TOKEN`. It uses your Claude plan. Without it, clashes open an issue.

## Building

```
./gradlew :smarttubetv:assembleStlumovoDebug
```

MIT licence, like SmartTube. See [LICENSE](../LICENSE). The Archivo font uses the SIL Open Font License.
