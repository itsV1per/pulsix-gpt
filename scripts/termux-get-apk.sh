#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

# Download the APK built by the repository's GitHub Actions workflow.
# Run: bash scripts/termux-get-apk.sh OWNER/REPOSITORY
REPO="${1:-}"
if [[ -z "$REPO" ]]; then
  echo "Usage: bash scripts/termux-get-apk.sh OWNER/REPOSITORY"
  echo "Example: bash scripts/termux-get-apk.sh yourname/PULSIX"
  exit 2
fi

if ! command -v gh >/dev/null 2>&1; then
  echo "GitHub CLI is missing. Install it in Termux with: pkg install gh"
  exit 2
fi
if ! gh auth status >/dev/null 2>&1; then
  echo "Sign in once with: gh auth login"
  exit 2
fi

mkdir -p "$HOME/storage/downloads/PULSIX"
DEST="$HOME/storage/downloads/PULSIX"
RUN_ID="$(gh run list --repo "$REPO" --workflow android.yml --status success --limit 1 --json databaseId --jq '.[0].databaseId')"
if [[ -z "$RUN_ID" || "$RUN_ID" == "null" ]]; then
  echo "No successful Android build found. Push to main or run the workflow in the GitHub Actions tab first."
  exit 1
fi

gh run download "$RUN_ID" --repo "$REPO" --name PULSIX-debug-apk --dir "$DEST"
echo "APK saved to: $DEST/app-debug.apk"
echo "Install it from your Downloads/PULSIX folder (allow installs from Termux/files when Android asks)."
