"""Checks that every Book of the Moon text fits on its page (a rough model of Minecraft's default font).

Run `python3 check_book_text.py` from the project root. The right page is 112 px wide and shows MAX_LINES lines
(see MoonBookScreen). Widths are approximate (the real font is a bitmap), so a page that is only 1-2 lines under the limit
is worth a look in the game.
"""
import json
import os
import re
import sys

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")
WIDTH, MAX_LINES = 112, 16

NARROW = {"i": 2, "l": 3, "t": 4, "f": 5, "k": 5, "I": 4, " ": 4, "!": 2, ".": 2, ",": 2, ":": 2, ";": 2, "'": 2,
          "|": 2, "(": 4, ")": 4, "[": 4, "]": 4, "*": 4, "\"": 5, "<": 5, ">": 5, "{": 5, "}": 5, "í": 3, "ì": 3,
          "«": 6, "»": 6, "@": 7, "~": 7}


def char_width(c, bold):
    return NARROW.get(c, 6) + (1 if bold else 0)


def wrap(text):
    """Greedy word wrap that honours \\n and the bold code, like Font.split."""
    lines, bold = [], False
    for paragraph in text.split("\n"):
        cur, curw, word, wordw = "", 0, "", 0
        tokens = re.split(r"(§.| )", paragraph)
        for tok in tokens + [None]:
            if tok is not None and tok.startswith("§"):
                bold = tok[1] == "l" if tok[1] in "lr" else bold
                continue
            if tok is None or tok == " ":
                if word:
                    if curw + (4 if cur else 0) + wordw > WIDTH and cur:
                        lines.append(cur)
                        cur, curw = word, wordw
                        while curw > WIDTH:                      # a very long word is cut by characters
                            lines.append(cur[:18])
                            cur, curw = cur[18:], sum(char_width(c, False) for c in cur[18:])
                    else:
                        cur, curw = (cur + " " + word if cur else word), curw + (4 if cur else 0) + wordw
                    word, wordw = "", 0
                continue
            word += tok
            wordw += sum(char_width(c, bold) for c in tok)
        lines.append(cur)
    return lines


def main():
    bad = 0
    for lang in ("es_es", "en_us"):
        with open(os.path.join(LANG, lang + ".json"), encoding="utf-8") as f:
            data = json.load(f)
        n = 1
        while f"book.wolfwalkers.moon.{n}" in data:
            lines = wrap(data[f"book.wolfwalkers.moon.{n}"])
            flag = "OVER" if len(lines) > MAX_LINES else ("tight" if len(lines) >= MAX_LINES - 1 else "")
            if flag == "OVER":
                bad += 1
            print(f"{lang} page key {n:2d}: {len(lines):2d} lines {flag}")
            n += 1
    print("pages that do not fit:", bad)
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
