#!/usr/bin/env bash
# Udemy 講座 cmp-recipe 用の Android 画面キャプチャを自動取得する。
#
# 対応する講座側の記録は udemy-courses/courses/cmp-recipe/images/captures/capture-manifest.yaml。
# 素材選択の原則（V0〜V4）は udemy-courses/docs/workflow/phase-6-visuals.md を参照。
#
# 使い方:
#   ./gradlew :androidApp:installDebug
#   scripts/course-capture/capture-android.sh [出力先ディレクトリ]
#
# 取得するもの（完成版アプリの状態）:
#   android-categories.png   カテゴリ一覧（API 実データ）
#   android-meals.png        Beef のレシピ一覧
#   android-detail.png       レシピ詳細（お気に入り登録済み・♥ 塗り）
#   android-favorites.png    お気に入り一覧（3件）
#   android-error-retry.png  ネットワーク切断時の Error + Retry
#
# android-hello.png / android-category-grid.png は完成版には存在しない画面なので、
# git 履歴の途中コミットを worktree に切り出してビルドする（下部の NOTE 参照）。

set -euo pipefail

PKG="jp.myntai.udemy.recipe"
ACTIVITY=".MainActivity"
OUT="${1:-./captures}"

mkdir -p "$OUT"

command -v adb >/dev/null || { echo "adb が PATH にありません" >&2; exit 1; }
[ -n "$(adb devices | awk 'NR>1 && $2=="device"')" ] || { echo "接続中のエミュレータがありません" >&2; exit 1; }

# 画面サイズから相対座標でタップ位置を決める（別解像度の AVD でも動くように）
read -r W H <<<"$(adb shell wm size | sed 's/.*: //; s/x/ /')"
tap() { adb shell input tap "$(python3 -c "print(int($W*$1))")" "$(python3 -c "print(int($H*$2))")"; }
shot() { adb exec-out screencap -p > "$OUT/$1"; echo "  -> $OUT/$1"; }

# --- ステータスバーを固定する（時計 10:00 / 電池満充電 / デバッグアイコン非表示） ---
# 素材の再現性を上げるため。撮り直しても常に同じステータスバーになる。
demo() { adb shell am broadcast -a com.android.systemui.demo "$@" >/dev/null; }
statusbar_clean() {
  adb shell settings put global sysui_demo_allowed 1
  demo -e command enter
  demo -e command clock -e hhmm 1000
  demo -e command battery -e level 100 -e plugged false
  demo -e command notifications -e visible false
  demo -e command network -e mobile hide
  demo -e command network -e wifi show -e level 4 -e fully true
}
statusbar_offline() {   # Error 画面用: 「圏外なのに WiFi 満タン」の矛盾を避ける
  demo -e command network -e wifi hide -e mobile hide
}
statusbar_exit() { demo -e command exit; }

restart_app() {
  adb shell am force-stop "$PKG"
  sleep 1
  adb shell am start -W -n "$PKG/$ACTIVITY" >/dev/null
  sleep 6
}

echo "== ステータスバーを固定 =="
statusbar_clean

echo "== ① カテゴリ一覧 =="
restart_app
statusbar_clean   # アプリ再起動で SystemUI 側が戻ることがあるため再適用
sleep 2
shot android-categories.png

echo "== ② レシピ一覧（Beef） =="
tap 0.26 0.30      # 左上のカテゴリカード = Beef（アルファベット順の先頭なので名前を直書きしない）
sleep 5
shot android-meals.png

echo "== ③ レシピ詳細＋お気に入り =="
tap 0.50 0.24      # レシピ一覧の1件目
sleep 5
tap 0.89 0.91      # お気に入り FAB
sleep 3
shot android-detail.png

echo "== ④ お気に入り一覧（3件になるよう2件追加） =="
adb shell input keyevent KEYCODE_BACK; sleep 3
for Y in 0.62 0.81; do   # レシピ一覧の5件目・7件目
  tap 0.50 "$Y"; sleep 5
  tap 0.89 0.91; sleep 2
  adb shell input keyevent KEYCODE_BACK; sleep 3
done
tap 0.75 0.92       # BottomNavigation: Favorites
sleep 4
shot android-favorites.png

echo "== ⑤ Error + Retry（ネットワーク切断） =="
adb shell svc wifi disable; adb shell svc data disable
sleep 2
restart_app
statusbar_clean
statusbar_offline
sleep 2
shot android-error-retry.png

echo "== 後始末: ネットワーク復帰 / デモモード解除 =="
adb shell svc wifi enable; adb shell svc data enable
statusbar_exit

echo
echo "完了。$OUT を udemy-courses/courses/cmp-recipe/images/captures/ にコピーする。"
echo
cat <<'NOTE'
NOTE: 完成版に存在しない2枚は git 履歴から作る。
  android-hello.png        423d68f (Initialize new Compose Multiplatform project structure)
  android-category-grid.png 6c44d2e (Connect UI screens to MealViewModel with UIState handling)
                            ※ INTERNET パーミッションはこの時点の manifest に無いので、
                              ビルド前に androidMain/AndroidManifest.xml へ追加する
                              （スライドが受講者に指示している手順そのもの）
手順:
  git worktree add /tmp/app-hello 423d68f
  cp local.properties /tmp/app-hello/
  (cd /tmp/app-hello && ./gradlew :composeApp:installDebug)   # 旧構成はモジュール名が composeApp
  adb shell am start -W -n jp.myntai.udemy.recipe/.MainActivity
  adb exec-out screencap -p > android-hello.png
  git worktree remove /tmp/app-hello
NOTE
