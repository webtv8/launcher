#!/usr/bin/env bash
# 生成 GitHub Release 修改说明（由 .github/workflows/release.yml 调用）
# 用法: scripts/gen-release-notes.sh [输出文件]
# 环境变量:
#   BEFORE          本次推送前的 commit SHA（push 事件自动传入，可空）
#   GITHUB_RUN_NUMBER   构建编号
#   GITHUB_SHA          本次 HEAD commit
set -euo pipefail

OUT="${1:-/tmp/release-notes.md}"
VERSION="$(grep -oP 'versionName\s+"\K[^"]+' app/build.gradle | head -1)"
SHORT_SHA="$(git rev-parse --short HEAD)"
BUILD_NO="${GITHUB_RUN_NUMBER:-0}"
BUILD_DATE="$(date +%Y-%m-%d)"
REPO_URL="https://github.com/webtv8/launcher"

# 提交范围：优先取本次推送的实际增量（BEFORE 校验存在性，防止首次构建/force push 时取空）
BEFORE="${BEFORE:-}"
RANGE=""
if [ -n "$BEFORE" ] \
   && [ "$BEFORE" != "0000000000000000000000000000000000000000" ] \
   && git cat-file -e "$BEFORE" 2>/dev/null; then
  RANGE="$BEFORE..HEAD"
fi

{
  echo "## 🚗 KT3 Launcher · ${VERSION}"
  echo ""
  echo "| 项目 | 值 |"
  echo "|------|-----|"
  echo "| 构建 | build #${BUILD_NO}（${BUILD_DATE}） |"
  echo "| 提交 | [\`${SHORT_SHA}\`](${REPO_URL}/commit/${SHORT_SHA}) |"
  echo "| 签名 | 飞思卡尔平台签名（platform.pk8 / platform.x509.pem） |"
  echo "| 对齐 | zipalign 4 字节对齐 · APK v1+v2 双签名 |"
  echo ""
  # 提交明细：优先本次推送增量，否则回退最近 10 条
  if [ -n "$RANGE" ]; then
    echo "### 本次更新内容"
    echo ""
    git log --pretty=format:"- \`%h\` %s" "$RANGE"
    echo ""
  else
    echo "### 最近提交（首次构建或手动触发）"
    echo ""
    git log --pretty=format:"- \`%h\` %s" -10
    echo ""
  fi
  # 当前 commit 的正文（过滤空行与 git merge 冲突注释行）
  BODY="$(git log -1 --pretty=format:"%b" | sed -e '/^[[:space:]]*$/d' -e '/^[[:space:]]*#/d')"
  if [ -n "$BODY" ]; then
    echo ""
    echo "### 详细说明"
    echo ""
    echo "$BODY"
    echo ""
  fi
  echo "### 安装说明"
  echo ""
  echo "1. 下载下方附件 \`${VERSION}\`（文件名含 \`fsl-signed\`，即飞思卡尔平台签名版）"
  echo "2. U 盘安装，或 adb 安装：\`adb install -r KT3-Launcher_*.apk\`"
  echo "3. 如遇签名冲突（已装过第三方签名版本），先卸载旧版再安装"
  echo ""
  echo "---"
  echo "*由 GitHub Actions 自动构建并签名 · [查看源码](${REPO_URL}/tree/${SHORT_SHA})*"
} > "$OUT"

echo "修改说明已生成 -> $OUT"
