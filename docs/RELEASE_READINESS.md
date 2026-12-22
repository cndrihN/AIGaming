# Release readiness and signing

AIGaming does not commit signing material. The signed release workflow is triggered only by a version tag matching `v*`; it must fail closed when signing secrets are missing.

## Required GitHub Actions secrets

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | Base64 encoding of the release JKS/PKCS12 keystore file |
| `ANDROID_KEYSTORE_PASSWORD` | Keystore password |
| `ANDROID_KEY_ALIAS` | Signing key alias |
| `ANDROID_KEY_PASSWORD` | Private-key password |

To create a base64 value locally, use `base64 -w 0 release-key.jks` on Linux. On macOS, use `base64 < release-key.jks | tr -d '\\n'`. Paste the result into the GitHub Actions secret; never add the keystore, passwords, exported base64, or signing files to Git.

Back up the keystore and passwords in a secure offline location. Losing the key can prevent updates to an installed app signed with it. Do not generate a new production key for each release.

## Release workflow

1. Confirm the `main` branch CI is green and review the exact commit to release.
2. Configure the four signing secrets above.
3. Push an annotated version tag, for example `git tag -a v1.0.0 -m "AIGaming 1.0.0" && git push origin v1.0.0`.
4. The workflow builds a signed APK and Android App Bundle, verifies signatures, generates SHA-256 checksums, installs a prior-version APK and performs an in-place APK upgrade on an API 35 emulator, then attaches the release artifacts to the GitHub Release.
5. Confirm the Actions run is successful and independently preserve its artifact checksum and release provenance.

The first install/upgrade test uses a lower-version APK built from the same source revision to validate package/signature/upgrade mechanics. It does not replace upgrade testing from every previously distributed production version.

## Remaining release verification

- Install and upgrade on physical Android devices, including API 30 and API 37 when supported hardware/SDKs are available.
- Verify app data migration, Keystore behavior, deep links, network failures, offline cache recovery, accessibility and performance.
- Confirm application signing certificate and checksums through an independent release-review process.
- Do not call a debug APK a signed release. Do not call a tag-triggered release complete until the signed workflow and all install/upgrade checks succeed.
