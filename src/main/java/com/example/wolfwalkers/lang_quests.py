"""Texts of the errand list (screen opened with a key, ñ by default, with "Retirarse" per errand).

Run `python3 lang_quests.py` from the project root: it MERGES these keys into the language files (it never removes other
keys, so it can be run again after any of the other generate_*.py / lang_*.py scripts). Spanish goes into es_es and is copied
to the other Spanish variants (Minecraft only falls back to en_us); English goes into en_us.
"""
import json
import os
import shutil

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")

ES = {
    "key.wolfwalkers.quests": "Ver mis encargos",
    "screen.wolfwalkers.quests.title": "Tus encargos",
    "screen.wolfwalkers.quests.abandon": "Retirarse",
    "screen.wolfwalkers.quests.sure": "¿Seguro?",
    "screen.wolfwalkers.quests.close": "Cerrar",
    "screen.wolfwalkers.quests.none": "No llevas ningún encargo.",
    "screen.wolfwalkers.quests.loading": "Cargando...",
    "quest.wolfwalkers.fetch": "Traer %1$s × %2$s (llevas %3$s)",
    "quest.wolfwalkers.hunt": "Cazar: %1$s (%2$s/%3$s)",
    "quest.wolfwalkers.message": "Llevar un mensaje al %1$s (hacia el %2$s, a unos %3$s bloques)",
    "quest.wolfwalkers.message.done": "Mensaje entregado: vuelve con quien te lo encargó (%1$s)",
    "quest.wolfwalkers.detail": "Encargo de: %1$s, cerca de %2$s, %3$s · %4$s",
    "quest.wolfwalkers.time": "quedan %1$s min",
    "quest.wolfwalkers.expired": "expirado",
    "favor.wolfwalkers.abandoned": "Te retiraste del encargo (%1$s de reputación).",
}

EN = {
    "key.wolfwalkers.quests": "View my errands",
    "screen.wolfwalkers.quests.title": "Your errands",
    "screen.wolfwalkers.quests.abandon": "Give up",
    "screen.wolfwalkers.quests.sure": "Sure?",
    "screen.wolfwalkers.quests.close": "Close",
    "screen.wolfwalkers.quests.none": "You are not carrying any errand.",
    "screen.wolfwalkers.quests.loading": "Loading...",
    "quest.wolfwalkers.fetch": "Bring %1$s × %2$s (you have %3$s)",
    "quest.wolfwalkers.hunt": "Hunt: %1$s (%2$s/%3$s)",
    "quest.wolfwalkers.message": "Take a message to the %1$s (to the %2$s, about %3$s blocks away)",
    "quest.wolfwalkers.message.done": "Message delivered: go back to whoever sent you (%1$s)",
    "quest.wolfwalkers.detail": "Errand from: %1$s, near %2$s, %3$s · %4$s",
    "quest.wolfwalkers.time": "%1$s min left",
    "quest.wolfwalkers.expired": "expired",
    "favor.wolfwalkers.abandoned": "You gave up the errand (%1$s standing).",
}


def merge(path, extra):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    data.update(extra)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def main():
    merge(os.path.join(LANG, "es_es.json"), ES)
    merge(os.path.join(LANG, "en_us.json"), EN)
    for variant in ("es_cl", "es_ar", "es_mx", "es_uy", "es_ve", "es_ec"):
        shutil.copyfile(os.path.join(LANG, "es_es.json"), os.path.join(LANG, variant + ".json"))
    print(f"{len(ES)} Spanish and {len(EN)} English keys merged")


if __name__ == "__main__":
    main()
