# Frapper for Android

Native Android client for Frapper, a personal language-learning service that stores Polish and English
phrase pairs with highlighted grammatical constructions. The app talks to the Frapper HTTP API
(the backend: [romi477/frapper_app](https://github.com/romi477/frapper_app)) and reproduces its web UI on a phone,
except the Stories feature.

## Status

Version 1.0.1. See [CHANGELOG.md](CHANGELOG.md).

## Requirements

- Android 16 (API 36) or newer device
- Android Studio with Android SDK platform 37
- A running Frapper backend reachable over **HTTPS** (cleartext HTTP is not supported)

## Build

```bash
./gradlew assembleDebug          # debug APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest      # JVM unit tests
./gradlew lint
```

Gradle needs a JDK. From a shell without Java installed, use the one bundled with Android Studio:

```bash
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
```

## First run

The app opens on Settings. Enter the server URL (`https://…`), username and password, then
**Save and continue**: the app checks the credentials against `GET /api/phrase/stats` and saves them
only if the server accepts them. The password is stored encrypted with an Android Keystore key and
is excluded from backups.

## Tech stack

Kotlin, Jetpack Compose, Material 3, Navigation Compose, Retrofit + OkHttp + kotlinx.serialization,
Jetpack DataStore. Single `:app` module, packaged by feature; manual dependency injection.

## Documentation

- [AGENTS.md](AGENTS.md): architecture, API contract, domain rules, conventions
- Backend and its web UI: [romi477/frapper_app](https://github.com/romi477/frapper_app)

## License

[MIT](LICENSE)
