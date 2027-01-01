#!/usr/bin/env bash
# Send the module zip to a Telegram chat.
set -euo pipefail

file="${1:?usage: telebot.sh <file>}"
: "${BOT_TOKEN:?Add the BOT_TOKEN repository secret}"
: "${CHAT_ID:?Add the CHAT_ID repository secret}"

[ -f "$file" ] || { echo "error: File not found: $file" >&2; exit 1; }
# Bot API upload limit
[ "$(stat -c%s "$file")" -le $((50 * 1000 * 1000)) ] || { echo "error: file is over 50 MB" >&2; exit 1; }

esc() { sed -e 's/&/\&amp;/g' -e 's/</\&lt;/g' -e 's/>/\&gt;/g'; }

# Keep the caption under Telegram's 1024 character limit
commit_msg=$(git log -1 --pretty=%s | cut -c1-300 | esc)
name=$(basename "$file" .zip | esc)

caption="<b>$name</b>
<pre>$commit_msg</pre>
<a href=\"$COMMIT_URL\">Commit</a> | <a href=\"$RUN_URL\">Workflow run</a>"

response=$(curl -sS "https://api.telegram.org/bot$BOT_TOKEN/sendDocument" \
	-F document=@"$file" \
	-F chat_id="$CHAT_ID" \
	-F parse_mode=HTML \
	--form-string caption="$caption")

if [ "$(jq -r .ok <<<"$response")" != "true" ]; then
	echo "Telegram error: $(jq -r .description <<<"$response")" >&2
	exit 1
fi
echo "Sent $file to Telegram"
