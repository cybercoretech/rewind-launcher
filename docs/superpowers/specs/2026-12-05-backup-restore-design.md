# Backup and restore (part 1: export and import) — design

**Why:** Rewind keeps the whole setup in one file (`files/config.json`) and turns Android's own backup off for privacy, so a lost, reset or replaced phone loses the setup. The owner called backup the most important missing feature. Nova's built-in backup to a file or Google Drive is the model. Part 2 (automatic backups to a chosen folder) is a separate PR.

## Decided with the owner

- **Where:** Settings → **Backup & restore**, a new row opening its own screen.
- **Export:** Android's "Save to…" screen, suggested name `rewind-backup-YYYY-MM-DD-HHMM.json`. Any place the system offers works: phone storage, Google Drive, OneDrive, Dropbox, MEGA, Proton Drive, pCloud (all six checked on the S25: each registers a documents provider).
- **Import:** pick a file → Rewind checks it and shows a summary before anything changes (when it was made, pages, dock apps, apps not installed here) → **Replace my setup**.
- **Safety:** the setup in use is kept before an import replaces it; **Undo last import** stays available until the next import. A broken file, a non-Rewind file or one from a newer Rewind is refused with a plain message and nothing changes.
- **Privacy:** no INTERNET permission, no accounts. The screen says the file is plain text anyone holding it can read. Encryption is a possible later option.
- **Not now:** automatic backups (part 2), importing Nova backups, encryption.

## Approaches considered

- **A. System file picker (Storage Access Framework) — chosen.** No permissions, no network; every installed cloud app that offers a documents provider is a destination.
- **B. Direct cloud APIs (Drive, OneDrive, Dropbox, MEGA, Proton, pCloud).** Needs INTERNET (the privacy gate forbids it), six sign-ins and six SDKs. Rejected.
- **C. Android Auto Backup.** Google-only, invisible to the user, and turned off on purpose. Rejected.

## The file

- JSON: `{"format":"rewind-backup","version":1,"created":"2026-12-05T18:30","app":"<versionName>","config":{…the config exactly as saved…}}`.
- Reading accepts that, and also a bare `config.json` (a copy taken by hand).
- **Refusals**, each with its own message:
  - not JSON, or neither shape → "This isn't a Rewind backup."
  - `format` right but `version` above 1, or the config has settings this build doesn't know (strict reading fails, a reading that ignores unknown keys succeeds) → "This backup was made by a newer Rewind. Update Rewind, then import it."
  - config fails to read or fails validation for another reason → "This backup is damaged and can't be used." (the reason in smaller text).
- Files over 4 MB are refused unread ("too large to be a Rewind backup").

## Apps that aren't installed

**Ruling (changed from what the owner approved — reported to them):** the approved text said missing apps stay in the layout and appear once installed. Rewind's start-up clean-up (`pruneUninstalled`) removes apps that aren't installed every cold start, so they would vanish at the next restart anyway, silently. Instead the import runs the same clean-up at once: apps whose activity was renamed are remapped, apps not installed are left out, and the summary says so before you confirm ("3 apps aren't installed on this phone and will be left out: …"). Keeping placeholders for missing apps is a possible later feature.

## Behaviour details

- Import replaces the whole config in one step through the existing save path (atomic write). The previous config is written first to `files/config.before-import.json` (atomic too); if that write fails the import doesn't happen.
- Undo writes the kept config back as the current one and deletes the kept file. A second import overwrites the kept file with the setup in use at that moment.
- `onboarded` is taken from the backup as is (a backup is always of an onboarded setup), so importing on a fresh install skips nothing the user needs.
- Export writes the config currently shown (after any pending save), never a stale file.
- Reading and writing the chosen file happen off the main thread; a failed write says "Couldn't save the backup there." and leaves nothing half-written that Rewind knows of.

## Left to the builder

- Screen layout and wording beyond the messages above; the summary's look; test names.
