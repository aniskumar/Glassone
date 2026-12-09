# Glass One – One UI-style Personalise + Launcher + Dynamic Island + Claude Studio

## Get the APK (no local setup)
1. Create an empty GitHub repo, push this folder (`git init && git add . && git commit -m init && git push`).
2. Open the **Actions** tab -> "Build debug APK" -> wait ~5 min.
3. Open the finished run -> **Artifacts** -> download `app-debug-apk` -> unzip -> `app-debug.apk`.
4. Copy it to your phone, open it, allow "Install unknown apps".

## Build locally
Android Studio (Koala+) -> Open this folder -> Run. Or CLI (JDK 17 + Android SDK):
`gradle wrapper --gradle-version 8.9 && ./gradlew assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`

## First run
Personalise > Dynamic Island: grant Overlay, Notification access, Notifications, Bluetooth, then start the island.
Personalise > Launcher: set as default home. Claude Studio: paste an Anthropic API key (optional; offline presets work without).
