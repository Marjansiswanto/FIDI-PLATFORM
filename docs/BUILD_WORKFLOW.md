# Build workflow

1. Push project files to `main` or manually dispatch the v5.4.0 workflow.
2. Workflow provisions JDK 17, Gradle 8.11.1 and Android command-line tools using `android-actions/setup-android@v4`.
3. Installs `platform-tools`, `platforms;android-36`, and `build-tools;36.0.0`.
4. Runs `:app:assembleDebug` and `:app:testDebugUnitTest`.
5. Packages `app-debug.apk`, SHA-256, source manifest, build manifest and test report in one ZIP artifact.

No release keystore or signing secret is required for debug build.
