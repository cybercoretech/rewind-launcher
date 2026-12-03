# Privacy charter

1. No `android.permission.INTERNET`: Rewind cannot reach the network.
2. No trackers: no analytics, crash reporting, ads, Firebase or Play Services code or dependencies.
3. No account: nothing to sign in to, nothing is synced anywhere.
4. No analytics: no telemetry of any kind, not even local-to-remote opt-in.
5. Packs only from files you pick: icon packs and other content are loaded solely from files you choose.

`tools/privacy-gate.sh` enforces rules 1 and 2 in CI on both APKs, the R8 mapping and the runtime classpaths.
