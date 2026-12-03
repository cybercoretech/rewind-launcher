# tools

Privacy rails vendored from Ghostdeck commit 34bb178 (GPL-3.0-or-later). "Ghostdeck" is replaced by "Rewind" in
messages; behaviour is unchanged. Scripts carry a `# Vendored from` line. Data files cannot, so:

- `trackers.txt`: vendored line is a `#` comment (the gate ignores comment lines).
- `tests/fixtures/*`: vendored verbatim from `tools/tests/fixtures/` (they still mention the Ghostdeck package name; test data only).
