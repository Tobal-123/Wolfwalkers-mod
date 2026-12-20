#!/usr/bin/env python3
"""Añade las claves de idioma de la 1.11 (tablero de ajedrez, comerciantes errantes) a todos los lang, sin tocar el resto.
Uso: python add_lang_keys_1_11.py <carpeta assets/wolfwalkers/lang>. Idempotente: no pisa claves que ya existan."""
import json, sys, pathlib

EN, ES = {}, {}

def both(key, en, es):
    EN[key], ES[key] = en, es

# ---- tablero
both("block.wolfwalkers.chess_board", "Chess of the Two Cultures", "Ajedrez de las dos culturas")
both("screen.wolfwalkers.chess.close", "Close (the game is kept)", "Cerrar (la partida se guarda)")
both("screen.wolfwalkers.chess.reset", "New game", "Reiniciar partida")
both("screen.wolfwalkers.chess.resign", "Resign", "Rendirse")
both("screen.wolfwalkers.chess.draw", "Offer a draw", "Proponer tablas")
both("screen.wolfwalkers.chess.swap", "Switch sides", "Cambiar de bando")
both("screen.wolfwalkers.chess.release", "Give up my seat", "Ceder mi asiento")
both("screen.wolfwalkers.chess.mode.0", "Mode: player vs player", "Modo: jugador contra jugador")
both("screen.wolfwalkers.chess.mode.1", "Mode: against the AI", "Modo: contra la IA")
both("screen.wolfwalkers.chess.mode.2", "Mode: watch the AI play", "Modo: ver jugar a la IA")
both("screen.wolfwalkers.chess.level.0", "AI: novice", "IA: novata")
both("screen.wolfwalkers.chess.level.1", "AI: casual", "IA: casual")
both("screen.wolfwalkers.chess.level.2", "AI: skilled", "IA: hábil")
both("screen.wolfwalkers.chess.promote", "Promote to...", "Coronar a...")
both("screen.wolfwalkers.chess.side.white", "Wolfwalkers (white)", "Wolfwalkers (blancas)")
both("screen.wolfwalkers.chess.side.black", "Villagers (black)", "Aldeanos (negras)")
both("screen.wolfwalkers.chess.turn", "Turn: %s", "Juegan: %s")
both("screen.wolfwalkers.chess.check", "Check! %s to move", "¡Jaque! Juegan: %s")
both("screen.wolfwalkers.chess.checkmate", "Checkmate! %s win", "¡Jaque mate! Ganan: %s")
both("screen.wolfwalkers.chess.resigned", "Resigned. %s win", "Rendición. Ganan: %s")
both("screen.wolfwalkers.chess.stalemate", "Stalemate: a draw", "Rey ahogado: tablas")
both("screen.wolfwalkers.chess.draw_result", "A draw", "Tablas")
both("screen.wolfwalkers.chess.moves", "Moves: %s", "Jugadas: %s")
PIECES = {
    "white": {"king": ("Shaman", "Chamán"), "queen": ("Mother Shaman", "Chamana Madre"),
              "bishop": ("Guardian villager", "Aldeano guardián"), "knight": ("Wolfwalker on a wolf", "Wolfwalker sobre un lobo"),
              "rook": ("Wolfwalker defensive tower", "Estructura defensiva Wolfwalker"), "pawn": ("Wolf", "Lobo")},
    "black": {"king": ("Villager king", "Aldeano rey"), "queen": ("Iron golem", "Gólem de hierro"),
              "bishop": ("Villager priest", "Sacerdote aldeano"), "knight": ("Villager knight on horseback", "Caballero aldeano a caballo"),
              "rook": ("Villager defensive tower", "Estructura defensiva aldeana"), "pawn": ("Armed villager", "Aldeano armado")},
}
for side, d in PIECES.items():
    for piece, (en, es) in d.items():
        both(f"piece.wolfwalkers.chess.{side}.{piece}", en, es)

# ---- comerciantes errantes y tabernas (se completan en sus fases)
both("entity.wolfwalkers.traveling_villager", "Traveling Villager Trader", "Comerciante aldeano errante")
both("entity.wolfwalkers.wolfwalker_trader", "Wandering Wolfwalker Trader", "Comerciante Wolfwalker errante")
both("item.wolfwalkers.traveling_villager_spawn_egg", "Traveling Villager Trader Spawn Egg", "Huevo generador de comerciante aldeano errante")
both("item.wolfwalkers.wolfwalker_trader_spawn_egg", "Wandering Wolfwalker Trader Spawn Egg", "Huevo generador de comerciante Wolfwalker errante")
both("message.wolfwalkers.trader.arrived", "A traveler has set up camp near the village.", "Un viajero ha instalado su puesto cerca de la aldea.")

if __name__ == "__main__":
    lang_dir = pathlib.Path(sys.argv[1])
    for f in sorted(lang_dir.glob("*.json")):
        data = json.loads(f.read_text(encoding="utf-8"))
        add = EN if f.stem.startswith("en_") else ES
        new = {k: v for k, v in add.items() if k not in data}
        if not new:
            print(f"= {f.name}: sin cambios")
            continue
        data.update(new)
        f.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"+ {f.name}: {len(new)} claves")
