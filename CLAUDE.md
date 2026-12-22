# ビルドとテスト

## 変更のたびに実行する

- コンパイル: `./gradlew :shared:compileKotlinJvm`
- ユニットテスト: `./gradlew :shared:jvmTest`
  - 1クラスだけ: `./gradlew :shared:jvmTest --tests "*FavoritesViewModelTest"`
- lint は改修の最後に1回だけ: `./gradlew :shared:lintAndroidMain`

## 完了の条件

次の3つがすべて通るまで「完了」と報告しない。

1. `:shared:compileKotlinJvm` が成功する
2. `:shared:jvmTest` が成功する（既存のテストを消したり @Ignore したりして通さない）
3. 変更したクラスに対応するテストがある。無ければ追加する

失敗したら、エラーの原因を直してから再実行する。3回直しても通らなければ、止まって状況を報告する。

## やらないこと

- `./gradlew build`、`./gradlew test`（全バリアント）は実行しない。時間がかかる
- `gradle/libs.versions.toml` への依存追加は、提案だけして人間の確認を待つ
- 署名関連のファイルは読まない・書かない
