# 🚀 Rewind release process

This project publishes signed Android artifacts to GitHub Releases first.
Google Play is intentionally out of scope for this release track. F-Droid
metadata is prepared here and is submitted separately through `fdroiddata`.

## 🔐 Create the local release keystore

Keep the keystore outside the repository. The recommended location is:

```text
/home/raven/Vaults/android/rewind-launcher-release.p12
```

Create it with a hidden password prompt and do not paste either password into
chat, source control, or GitHub issues:

```sh
mkdir -p "$HOME/Vaults/android"
keytool -genkeypair \
  -keystore "$HOME/Vaults/android/rewind-launcher-release.p12" \
  -storetype PKCS12 \
  -alias rewind-release \
  -keyalg RSA \
  -keysize 4096 \
  -validity 9125 \
  -dname "CN=Cybercore Tech, OU=Rewind Launcher, O=Cybercore Tech, L=Unknown, ST=Unknown, C=US"
chmod 600 "$HOME/Vaults/android/rewind-launcher-release.p12"
```

Back up the keystore and both passwords in separate secure storage. Losing
the signing key prevents updates to the same Android application identity.

## 🧪 Beta and release candidate sequence

Use monotonically increasing version codes:

| Stage | Version name | Example version code |
|---|---|---:|
| Current preview | `0.1.0-alpha` | `1` |
| Beta | `0.1.0-beta.1` | `2` |
| Release candidate | `0.1.0-rc.1` | `3` |
| Stable | `0.1.0` | `4` |

Run the `Release` workflow manually from `main`. Supply the version name,
version code, tag name, and prerelease flag. The workflow builds a signed APK
and AAB, verifies both signatures, runs privacy gates, writes SHA-256
checksums, and publishes the GitHub Release.

Required GitHub Actions secrets:

- `REWIND_RELEASE_KEYSTORE_BASE64`
- `REWIND_RELEASE_STORE_PASSWORD`
- `REWIND_RELEASE_KEY_ALIAS`
- `REWIND_RELEASE_KEY_PASSWORD`

The base64 value is only a transport encoding of the PKCS12 keystore; it is
not a replacement for repository secret protection.

## 📦 Local signing verification

With the signing environment loaded locally:

```sh
./gradlew clean assembleRelease bundleRelease \
  -PrewindVersionCode=2 \
  -PrewindVersionName=0.1.0-beta.1
apksigner verify --verbose app/build/outputs/apk/release/app-release.apk
jarsigner -verify -verbose -certs \
  app/build/outputs/bundle/release/app-release.aab
sha256sum app/build/outputs/apk/release/app-release.apk \
  app/build/outputs/bundle/release/app-release.aab
```

## 🤖 F-Droid handoff

`docs/fdroid-metadata.yml` is a submission draft, not the F-Droid index.
Copy it to the F-Droid `fdroiddata` checkout under
`metadata/net.cybercoretech.rewind.yml`, then run `fdroid lint` and the
metadata/build checks required by F-Droid before opening a submission merge
request. Do not upload signing keys to F-Droid; F-Droid builds and signs its
own artifacts.
