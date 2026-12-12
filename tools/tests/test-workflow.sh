#!/usr/bin/env bash
# Vendored from Ghostdeck 34bb178:tools/tests/test-workflow.sh
# CI must run once per PR update: push only on main, PRs separately, and a
# concurrency group that cancels superseded runs. It also pins the privacy
# gate steps and the rewind-debug artifact (Rewind addition).
set -euo pipefail
root="$(cd "$(dirname "$0")/../.." && pwd)"
python3 - "${1:-$root/.github/workflows/android.yml}" <<'PY'
import sys
import yaml

wf = yaml.safe_load(open(sys.argv[1]))
on = wf.get(True, wf.get("on"))  # PyYAML reads the bare key `on` as True
problems = []
if (on.get("push") or {}).get("branches") != ["main"]:
    problems.append("on.push.branches must be ['main']")
if "pull_request" not in on:
    problems.append("on.pull_request is missing")
conc = wf.get("concurrency") or {}
if conc.get("cancel-in-progress") is not True:
    problems.append("concurrency.cancel-in-progress must be true")
if not conc.get("group"):
    problems.append("concurrency.group is missing")
# The privacy rails must run in CI: the gate on both APKs, the R8 mapping and both runtime classpaths.
steps = [st for job in (wf.get("jobs") or {}).values() for st in job.get("steps", [])]
runs = "\n".join(st.get("run", "") for st in steps if "run" in st)
for needle in (
    "tools/privacy-gate.sh apk app/build/outputs/apk/debug/app-debug.apk",
    "tools/privacy-gate.sh apk app/build/outputs/apk/release/app-release-unsigned.apk",
    "tools/privacy-gate.sh mapping < app/build/outputs/mapping/release/mapping.txt",
    "tools/privacy-gate.sh gradle releaseRuntimeClasspath",
    "tools/privacy-gate.sh gradle debugRuntimeClasspath",
    "bash tools/tests/test-privacy-gate.sh",
    "assembleRelease",
    # Plain Kotlin/JVM modules have no testDebugUnitTest task: their tests run only when named.
    ":core:model:test",
    ":core:data:test",
):
    if needle not in runs:
        problems.append("workflow must run: " + needle)
uploads = [st for st in steps if str(st.get("uses", "")).startswith("actions/upload-artifact")]
if not any((u.get("with") or {}).get("name") == "rewind-debug" for u in uploads):
    problems.append("workflow must upload the artifact rewind-debug")
# Robolectric fetches a ~200 MB Android jar per run; Maven Central refusing it fails every test task, so it is cached.
caches = [st for st in steps if str(st.get("uses", "")).startswith("actions/cache")]
if not any(".m2/repository/org/robolectric" in str((c.get("with") or {}).get("path", "")) for c in caches):
    problems.append("workflow must cache ~/.m2/repository/org/robolectric")
for p in problems:
    print("FAIL", p)
if not problems:
    print("ok   workflow triggers, concurrency, privacy gate steps, artifact and Robolectric cache")
sys.exit(1 if problems else 0)
PY
