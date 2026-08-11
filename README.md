# udemy-cmp-recipe — Udemy 講座「Compose Multiplatform レシピ探索アプリ」リファレンス実装

このリポジトリは Udemy 講座の**完成版リファレンス実装**です。`main` の最新コミットが
講座の到達点にあたります。

## 段階的チェックアウトには使えません

**過去のコミットを「講座の進行に対応した途中経過」として使わないでください。**
`#38`（AGP 9 / Gradle 9 対応）でプロジェクト構成を大きく作り替えたため、
`#1`〜`#37` は現在の講座が教える構成と一致しません。

| | `#1`〜`#37` | `#38` 以降（現在の `main`） |
|---|---|---|
| モジュール構成 | 単一モジュール `composeApp/` | `shared/` + `androidApp/` + `desktopApp/` |
| 講座との整合 | ✗ 不一致 | ✓ 一致 |

AGP 9 では `com.android.application` プラグインを Kotlin Multiplatform プラグインと
同一モジュールに適用できなくなったため、講座・リファレンス実装ともに複数モジュール構成を
採用しています。

さらに `#1`〜`#37` には、そのままチェックアウトしても**アプリは起動するが画像が表示されない**
区間があります。Coil3 は `#5` で導入されますが、画像取得に必要な Ktor エンジンは `#16`、
Android の `INTERNET` パーミッションは `#24` まで入りません。**画面にエラーが出ないため
原因が分かりにくい**点に注意してください。講座本編では Coil3 の導入と同時に
両方を設定する手順を案内しています（受講資料「Coil3・Ktor 依存関係の追加」）。

過去の状態からスクリーンショットを撮る等の目的で古いコミットをビルドする場合は、
上記2点を必ず考慮してください。

---

This is a Kotlin Multiplatform project targeting Android, iOS, Desktop (JVM).

* [/shared](./shared/src) is for code that will be shared across all targets.
  It contains several subfolders:
  - [commonMain](./shared/src/commonMain/kotlin) is for code that’s common for all targets.
  - Other folders are for Kotlin code that will be compiled for only the platform indicated in the folder name.
    For example, if you want to use Apple’s CoreCrypto for the iOS part of your Kotlin app,
    the [iosMain](./shared/src/iosMain/kotlin) folder would be the right place for such calls.
    Similarly, if you want to edit the Desktop (JVM) specific part, the [jvmMain](./shared/src/jvmMain/kotlin)
    folder is the appropriate location.

* [/androidApp](./androidApp/src) is the Android application module (`com.android.application`).
* [/desktopApp](./desktopApp/src) is the Compose Desktop (JVM) application module.
* [/iosApp](./iosApp/iosApp) contains the iOS application. Even if you’re sharing your UI with Compose
  Multiplatform, you need this entry point for your iOS app. This is also where you should add SwiftUI code.

### Build and Run Android Application

To build and run the development version of the Android app, use the run configuration from the run widget
in your IDE’s toolbar or build it directly from the terminal:
- on macOS/Linux
  ```shell
  ./gradlew :androidApp:assembleDebug
  ```
- on Windows
  ```shell
  .\gradlew.bat :androidApp:assembleDebug
  ```

### Build and Run Desktop (JVM) Application

To build and run the development version of the desktop app, use the run configuration from the run widget
in your IDE’s toolbar or run it directly from the terminal:
- on macOS/Linux
  ```shell
  ./gradlew :desktopApp:run
  ```
- on Windows
  ```shell
  .\gradlew.bat :desktopApp:run
  ```

### Build and Run iOS Application

To build and run the development version of the iOS app, use the run configuration from the run widget
in your IDE’s toolbar or open the [/iosApp](./iosApp) directory in Xcode and run it from there.

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…
