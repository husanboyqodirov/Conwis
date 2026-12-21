# Conwis

Converse without struggles.

ConWis is an assistive Android app for people with hearing or speech
difficulties.

- **Speak:** type a sentence and the phone says it aloud, at the speed you choose.
- **Listen:** the other person speaks and their words appear as large text that
  you can copy, edit or share.
- **Practice:** an English pronunciation exercise with instant feedback and a score.

Speaking and listening work in English (US) and Korean. The app itself is
available in English, Korean and Uzbek and follows the phone's light or dark
theme.

## Screenshots

| Speak | Listen | Practice | Settings |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/speak.png" width="200" alt="Text to speech screen"> | <img src="docs/screenshots/listen.png" width="200" alt="Speech to text screen"> | <img src="docs/screenshots/practice.png" width="200" alt="Pronunciation practice screen"> | <img src="docs/screenshots/settings.png" width="200" alt="Settings screen"> |
| <img src="docs/screenshots/speak-dark.png" width="200" alt="Text to speech screen, dark theme"> | <img src="docs/screenshots/listen-dark.png" width="200" alt="Speech to text screen, dark theme"> | <img src="docs/screenshots/practice-dark.png" width="200" alt="Pronunciation practice screen, dark theme"> | <img src="docs/screenshots/settings-dark.png" width="200" alt="Settings screen, dark theme"> |

The screenshots are taken on an Android emulator by the **Screenshots**
workflow. Run it from the Actions tab to refresh them after a UI change.

## Requirements

- Android 7.0 (API 24) or newer
- A speech recognizer (usually the Google app) and a text-to-speech engine on the device

## Building

1. Install a recent Android Studio, or JDK 17+ and the Android SDK.
2. Add your Firebase config: download `google-services.json` for the
   `softromeda.myconwis` app from the Firebase console and put it in `app/`.
   The file is ignored by git, so it is never committed.
3. Build and test:

   ```sh
   ./gradlew assembleDebug testDebugUnitTest lintDebug
   ```

Library versions live in `gradle/libs.versions.toml`. Dependabot opens a pull
request each month when something has a newer version.

## Feedback storage and security

"Send feedback" writes one message to Firebase Realtime Database under
`/messages`. The database rules in
[`firebase/database.rules.json`](firebase/database.rules.json) let the app
create new messages only, check every field's type and length, and block all
reads and edits from the app. Publish them in the Firebase console (Realtime
Database → Rules) or with `firebase deploy --only database`.

## Continuous integration

GitHub Actions builds the app, runs the unit tests and lint on every push and
pull request. Without a `GOOGLE_SERVICES_JSON` repository secret it uses a
placeholder Firebase config, which is enough to build but not to send feedback.
