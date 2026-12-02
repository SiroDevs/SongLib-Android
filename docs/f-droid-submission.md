# F-Droid submission

SongLib has a dedicated `fdroid` product flavor. It does not apply the Sentry
Gradle plugin or package its SDK, and it removes all Sentry metadata from the
final manifest.

Build the same APK F-Droid will build:

```bash
./gradlew --no-daemon -PfdroidBuild=true :app:assembleFdroidRelease
```

The unsigned output is at:

```text
app/build/outputs/apk/fdroid/release/app-fdroid-release-unsigned.apk
```

## Submit a release

1. Increase `versionName` and `versionCode` before the release, then merge the
   release commit and create a matching annotated tag such as `v1.0.881`.
2. Build the F-Droid APK locally and inspect its merged manifest. It must not
   contain `io.sentry` entries.
3. Fork [fdroid/fdroiddata](https://gitlab.com/fdroid/fdroiddata), copy
   `fdroid/metadata/com.songlib.yml` to `metadata/com.songlib.yml`, and replace
   its `commit` value with the full SHA for the release tag:

   ```bash
   git rev-parse v1.0.881
   ```

4. Update the build block, `CurrentVersion`, and `CurrentVersionCode` if the
   version changed. Keep the declared Anti-Features unless the relevant
   functionality changes.
5. Open a merge request to `fdroid/fdroiddata`. Its pipeline will build the APK
   independently; do not upload a locally signed APK for the first submission.

The `fastlane/metadata/android/en-US` directory supplies the listing text,
icon, screenshots, and release notes F-Droid imports from this repository.
