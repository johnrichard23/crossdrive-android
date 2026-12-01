# Crossdrive

The Android app of CrossDrive Missions: join or volunteer on a mission trip,
read stories from recent missions, pray, and support the work. Built with
Kotlin, Jetpack Compose, and Material 3.

## Run it

Needs JDK 21 (or Android Studio's bundled JDK) and Android SDK 37.0.

```bash
scripts/setup-hooks.sh      # once per clone: ktlint + secrets check on commit, full gate on push
scripts/check.sh            # secrets, ktlint, detekt, lint, unit tests, debug & release builds
./gradlew installDebug      # installs Crossdrive Debug (runs against canned stub replies)
```

There is no backend yet; the base URLs in `config/*.properties` are
placeholders. Debug builds accept optional launch intent extras:

```bash
adb shell am start -n com.crossdrivemissions.crossdrive.debug/.app.MainActivity \
  --ez stub_api true \
  --ez simulate_offline true \
  --es feature_auth optional \
  --ez feature_onboarding true
```

## Branches

`main` is released code. `develop` is the integration branch. Work on
`feature/<name>` or `fix/<name>` from `develop` and open a pull request into
`develop`.

## Where things are

```
app/src/main/java/com/crossdrivemissions/crossdrive/
  app/          CrossdriveApplication, MainActivity, AppFeatures, AppContainer,
                AppCoordinator, RootScreen
  core/         AppEnvironment, AppLog, session, onboarding, push, connectivity,
                LaunchRouter
  features/     one package per screen or flow
  components/   CD-prefixed shared components built from the theme
  theme/        CrossdriveTheme and tokens (the only place hex colours live)
config/         debug, staging, and release environment properties + detekt config
scripts/        check.sh, check-secrets.sh, and git hooks
```
