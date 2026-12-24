#!/bin/bash
# SVG -> PNG with transparent corners, via installed Chrome.
set -eu
cd "$(dirname "$0")"
for x in icon:480 banner:840; do
 "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome" --headless=new --disable-gpu --hide-scrollbars --user-data-dir="$(mktemp -d)" \
  --default-background-color=00000000 --window-size="${x#*:},480" --screenshot="$PWD/../manager/res/drawable-nodpi/${x%:*}.png" "file://$PWD/${x%:*}.svg" 2>/dev/null
done
