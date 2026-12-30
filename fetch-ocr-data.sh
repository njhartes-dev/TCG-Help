#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p app/src/main/assets/tessdata
for lang in deu eng; do
  curl -fL "https://raw.githubusercontent.com/tesseract-ocr/tessdata/3.04.00/${lang}.traineddata" -o "app/src/main/assets/tessdata/${lang}.traineddata"
done
printf '%s\n' 'cb7eb42a7e972cec7ef904fe81825d7b547c46df684c814fdb11a930b13bca3a  app/src/main/assets/tessdata/deu.traineddata' 'c0515c9f1e0c79e1069fcc05c2b2f6a6841fb5e1082d695db160333c1154f06d  app/src/main/assets/tessdata/eng.traineddata' | sha256sum -c -
