"""Adds the pack-system dialogue lines and interface texts to every language file (keeps everything else).
Run:  python3 generate_pack_dialogues.py"""
import json, os, shutil
from dialogue_pack import all_lines
from lang_extra import ES, EN, REMOVE
LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/lang")
def load(n): return json.load(open(os.path.join(LANG, n + ".json"), encoding="utf-8"))
def save(n, d):
    with open(os.path.join(LANG, n + ".json"), "w", encoding="utf-8") as f:
        json.dump(d, f, ensure_ascii=False, indent=2); f.write("\n")
lines = all_lines()
es = load("es_es"); es.update(lines); es.update(ES); [es.pop(k, None) for k in REMOVE]; save("es_es", es)
en = load("en_us"); en.update(lines); en.update(EN); [en.pop(k, None) for k in REMOVE]; save("en_us", en)     # dialogue stays in Spanish, like the rest
for v in ("es_cl", "es_uy", "es_ec", "es_ar", "es_mx", "es_ve"): shutil.copyfile(os.path.join(LANG, "es_es.json"), os.path.join(LANG, v + ".json"))
print("lang updated:", len(lines), "dialogue lines")
