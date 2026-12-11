#!/usr/bin/env python3
"""Builds app/src/main/assets/emoji/<lang>.tsv from Unicode CLDR emoji annotations.

Each line is `<emoji>\t<keyword>|<keyword>|...` for an emoji the keyboard already shows
(EmojiData.kt, fully-qualified form), so a search result can be committed as is.
Skin-tone variants are left out: the base emoji is enough to find, and the picker keeps them.

Usage: python3 tools/build_emoji_names.py <dir with annotations_<lang>.json and
annotationsDerived_<lang>.json from github.com/unicode-org/cldr-json>
Data: Unicode CLDR, Unicode License v3 (LICENSES/Unicode-CLDR.txt).
"""
import json, re, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
LANGS = ["en", "es", "de", "pt"]
SKIN_TONES = set(chr(c) for c in range(0x1F3FB, 0x1F400))

def keyboard_emojis():
    source = (ROOT / "app/src/main/java/com/dvil/retui/keyboard/EmojiData.kt").read_text(encoding="utf-8")
    emojis = []
    for chunk in re.findall(r'^\s+"([^"]+)",\s*$', source, re.M):
        emojis.extend(e for e in chunk.split(" ") if e)
    return emojis

def bare(emoji):
    return emoji.replace("️", "")

def main(src):
    src = Path(src)
    emojis = [e for e in keyboard_emojis() if not any(ch in SKIN_TONES for ch in e)]
    by_bare = {}
    for e in emojis:
        by_bare.setdefault(bare(e), e)
    out_dir = ROOT / "app/src/main/assets/emoji"
    for lang in LANGS:
        annotations = {}
        for name, root in (("annotations", "annotations"), ("annotationsDerived", "annotationsDerived")):
            data = json.loads((src / f"{name}_{lang}.json").read_text(encoding="utf-8"))
            annotations.update(data[root]["annotations"])
        lines = []
        for emoji in emojis:
            entry = annotations.get(emoji) or annotations.get(bare(emoji))
            if not entry:
                continue
            words = []
            for phrase in entry.get("tts", []) + entry.get("default", []):
                phrase = phrase.strip().lower()
                parts = [phrase] + [p.strip() for p in phrase.split(":") if ":" in phrase]
                for part in parts:
                    part = part.replace("|", " ").replace("\t", " ").strip()
                    if part and part not in words:
                        words.append(part)
            if words:
                lines.append(f"{emoji}\t{'|'.join(words)}")
        (out_dir / f"{lang}.tsv").write_text("\n".join(lines) + "\n", encoding="utf-8")
        print(lang, len(lines), "emojis")

if __name__ == "__main__":
    main(sys.argv[1])
