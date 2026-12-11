#!/usr/bin/env python3
"""Turns the keyboard's SharedPreferences XML into a profile JSON that Settings > Restore accepts.

Useful to move a debuggable build to a release one without touching the phone's UI:
    adb shell run-as com.dvil.retui.keyboard cat shared_prefs/retui_keyboard.xml > prefs.xml
    python3 tools/prefs_to_profile.py prefs.xml profile.json
Keys the app does not accept in a profile are ignored on restore, so everything is copied.
The user dictionary (dictionary.words.v1) goes to the profile's "dictionary" field.
"""
import html, json, sys, time, xml.etree.ElementTree as ET

def main(src, dst):
    root = ET.parse(src).getroot()
    prefs, dictionary = {}, []
    for node in root:
        key = node.get("name")
        if node.tag == "string":
            value = node.text or ""
            if key == "dictionary.words.v1":
                dictionary = json.loads(value or "[]")
                continue
            prefs[key] = {"type": "string", "value": value}
        elif node.tag in ("boolean", "int", "long", "float"):
            raw = node.get("value")
            value = raw == "true" if node.tag == "boolean" else (float(raw) if node.tag == "float" else int(raw))
            prefs[key] = {"type": node.tag, "value": value}
    profile = {"version": 3, "exportedAt": int(time.time() * 1000), "preferences": prefs, "dictionary": dictionary}
    with open(dst, "w", encoding="utf-8") as out:
        json.dump(profile, out, ensure_ascii=False, indent=2)
    print(f"{len(prefs)} preferences, {len(dictionary)} dictionary words -> {dst}")

if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2])
