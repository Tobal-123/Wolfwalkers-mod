#!/usr/bin/env python3
"""Añade message.wolfwalkers.no_room a todos los lang de wolfwalkers (sin tocar el resto).
Uso: python add_lang_key.py <carpeta assets/wolfwalkers/lang>
Es idempotente: si la clave ya existe no la sobrescribe."""
import json, sys, pathlib

KEY = "message.wolfwalkers.no_room"
EN = "There is not enough room to return to human form."
ES = "No hay espacio suficiente para recuperar tu forma humana."

lang_dir = pathlib.Path(sys.argv[1])
for f in sorted(lang_dir.glob("*.json")):
    data = json.loads(f.read_text(encoding="utf-8"))
    if KEY in data:
        print(f"= {f.name}: ya tenía la clave")
        continue
    data[KEY] = EN if f.stem.startswith("en_") else ES
    # misma forma que el original: una sola línea, sin escapar tildes
    f.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"+ {f.name}")
