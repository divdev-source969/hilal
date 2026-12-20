"""Build step: download the adhan sounds listed in adhan-sources.txt and write their names.

- Each line is: <name> <url> | <display name>. A blank url keeps the placeholder in res/raw.
- Downloads go to app/src/main/res/raw/<name>.mp3, so they are packed into the APK.
- Writes app/src/main/res/values/adhan_names.xml with the display names.
A failed download only prints a warning; the build continues with the placeholder.
"""
import os
import subprocess
import tempfile
from xml.sax.saxutils import escape

RAW = "app/src/main/res/raw"
VALUES = "app/src/main/res/values"
rows = []

with open("adhan-sources.txt", encoding="utf-8") as f:
    for line in f:
        line = line.strip()
        if not line or line.startswith("#"):
            continue
        left, _, right = line.partition("|")
        parts = left.split()
        name = parts[0]
        url = parts[1] if len(parts) > 1 else ""
        label = right.strip() or name
        rows.append((name, label))

        if not url:
            print(f"[adhan] {name}: no link, keeping placeholder")
            continue
        fd, tmp = tempfile.mkstemp(suffix=".mp3")
        os.close(fd)
        result = subprocess.run(["curl", "-fsSL", "--max-time", "90", "-o", tmp, url])
        if result.returncode == 0 and os.path.getsize(tmp) > 20000:
            os.replace(tmp, os.path.join(RAW, f"{name}.mp3"))
            print(f"[adhan] {name}: downloaded as {label}")
        else:
            os.unlink(tmp)
            print(f"::warning::[adhan] {name}: download failed or too small, keeping placeholder")

items = "".join(f'    <string name="{n}_name">{escape(l)}</string>\n' for n, l in rows)
with open(os.path.join(VALUES, "adhan_names.xml"), "w", encoding="utf-8") as f:
    f.write('<?xml version="1.0" encoding="utf-8"?>\n<resources>\n' + items + "</resources>\n")
print("[adhan] names written")
