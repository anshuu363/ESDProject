#!/bin/sh
# Regenerates docs/Project_Report.pdf and docs/Database_Design.pdf
set -e
cd "$(dirname "$0")"
python3 build_report.py
CHROME="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
"$CHROME" --headless=new --disable-gpu --no-pdf-header-footer --print-to-pdf=../Project_Report.pdf "file://$PWD/report.html"
"$CHROME" --headless=new --disable-gpu --no-pdf-header-footer --print-to-pdf=../Database_Design.pdf "file://$PWD/database_design.html"
