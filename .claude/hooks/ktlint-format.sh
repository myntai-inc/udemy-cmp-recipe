#!/bin/bash
# .claude/hooks/ktlint-format.sh
# Edit / Write のあと、編集された .kt / .kts に ktlint --format をかける。
# 自動で直せない違反は標準エラーに出して exit 2（Claude Code に内容が渡る）。
FILE_PATH=$(jq -r '.tool_input.file_path')

case "$FILE_PATH" in
  *.kt | *.kts) ;;
  *) exit 0 ;;
esac

if ! OUTPUT=$(ktlint --format "$FILE_PATH" 2>&1); then
  echo "$OUTPUT" >&2
  exit 2
fi
