#!/usr/bin/env python3
"""Writes update.json, which the app reads to find updates (see AppVersionChecker).

release.py APK_DIR DOWNLOAD_URL CHANGELOG_FILE > update.json
"""
import json
import pathlib
import sys

apk_dir, url, changelog = sys.argv[1:]
apks = {}
for element in json.loads(pathlib.Path(apk_dir, "output-metadata.json").read_text(encoding="utf-8"))["elements"]:
    abi = next((f["value"] for f in element["filters"] if f["filterType"] == "ABI"), None)
    apks[abi] = f"{url}/{element['outputFile']}"

changes = [line.replace(" [skip ci]", "").strip() for line in pathlib.Path(changelog).read_text(encoding="utf-8").splitlines()]
json.dump({
    "package": {
        "downloadUrlList": [apks["armeabi-v7a"]],
        "downloadUrlList_arm64-v8a": [apks["arm64-v8a"]],
        "downloadUrlList_x86": [apks["x86"]],
        "downloadUrlList_x86_64": [apks["x86"]],
    },
    element["versionName"]: {
        "versionCode": element["versionCode"],
        "changelog": [change for change in changes if change][:10],
    },
}, sys.stdout, indent=2)
