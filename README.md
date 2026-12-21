# ZORO — personal offline music player (Android)

Kotlin · Jetpack Compose · Media3/ExoPlayer · Room · Storage Access Framework. No internet, no login, no ads.

## APK kaise banaye

**Option A — GitHub Actions (easiest, kuch install nahi karna)**
1. GitHub pe naya (private) repo banao, is poore folder ko push karo (branch `main`).
2. Repo → Actions → "Build ZORO APKs" run hone do (~5-8 min). Ya "Run workflow" dabao.
3. Run ke andar Artifacts → `zoro-apks` download karo → zip me `debug/` aur `release/` APK.

**Option B — Android Studio**
1. Android Studio (latest) → Open → ye folder. Gradle sync hone do.
2. Build → Build APK(s). Output: `app/build/outputs/apk/debug/app-debug.apk`
3. Release: `./gradlew assembleRelease` -> `app/build/outputs/apk/release/app-release.apk`

(Release APK debug key se sign hai — personal sideload ke liye theek hai, Play Store ke liye nahi.)

## Phone pe install (OnePlus Nord 5)
1. APK phone me copy karo, file manager se tap karo.
2. "Install unknown apps" allow karo us app ke liye.
3. ZORO kholo, notification permission Allow karo (media controls ke liye).
4. Home → Add music / playlist ke andar "Add songs" se audio files chuno.

## Battery
OnePlus background apps kill karta hai. Agar screen off hone pe music ruk jaye:
Settings → Apps → ZORO → Battery → "Unrestricted"/"Allow background activity".

## Tests
`./gradlew :app:testDebugUnitTest` — shuffle bag (Fisher-Yates) ke tests.
