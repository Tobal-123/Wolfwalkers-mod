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
both("screen.wolfwalkers.chess.side.white", "%s (white)", "%s (blancas)")
both("screen.wolfwalkers.chess.side.black", "%s (black)", "%s (negras)")
both("screen.wolfwalkers.chess.faction.wolf", "Wolfwalkers", "Wolfwalkers")
both("screen.wolfwalkers.chess.faction.villager", "Villagers", "Aldeanos")
both("screen.wolfwalkers.chess.cultures", "Swap the cultures' colours", "Intercambiar colores de culturas")
both("screen.wolfwalkers.chess.hint", "Right button: rotate · Wheel: zoom · R: reset view", "Botón derecho: girar · Rueda: zoom · R: restablecer vista")
both("screen.wolfwalkers.chess.end", "End the challenge", "Terminar el desafío")
both("screen.wolfwalkers.chess.versus", "Against: %s (%s)", "Contra: %s (%s)")
both("screen.wolfwalkers.chess.skill.0", "novice player", "jugador novato")
both("screen.wolfwalkers.chess.skill.1", "casual player", "jugador casual")
both("screen.wolfwalkers.chess.skill.2", "skilled player", "jugador hábil")
both("message.wolfwalkers.chess.win", "You beat %s!", "¡Le has ganado a %s!")
both("message.wolfwalkers.chess.lose", "%s beat you. A rematch?", "%s te ha ganado. ¿La revancha?")
both("message.wolfwalkers.chess.drawn", "A draw with %s.", "Tablas con %s.")
both("message.wolfwalkers.chess.paid", "%s pays you %s x %s.", "%s te paga %s x %s.")
both("message.wolfwalkers.chess.nopay", "%s has nothing left to bet today.", "%s ya no tiene nada que apostar hoy.")
both("message.wolfwalkers.chess.noboard", "%s has no chess board nearby.", "%s no tiene un tablero de ajedrez cerca.")
both("message.wolfwalkers.chess.busy", "Someone is already playing at that board.", "Alguien ya está jugando en ese tablero.")
both("screen.wolfwalkers.talk.chess", "Challenge to a game of chess", "Retar a una partida de ajedrez")
both("screen.wolfwalkers.chess.turn", "Turn: %s", "Juegan: %s")
both("screen.wolfwalkers.chess.check", "Check! %s to move", "¡Jaque! Juegan: %s")
both("screen.wolfwalkers.chess.checkmate", "Checkmate! %s win", "¡Jaque mate! Ganan: %s")
both("screen.wolfwalkers.chess.resigned", "Resigned. %s win", "Rendición. Ganan: %s")
both("screen.wolfwalkers.chess.stalemate", "Stalemate: a draw", "Rey ahogado: tablas")
both("screen.wolfwalkers.chess.draw_result", "A draw", "Tablas")
both("screen.wolfwalkers.chess.moves", "Moves: %s", "Jugadas: %s")
PIECES = {
    "wolf": {"king": ("Shaman", "Chamán"), "queen": ("Mother Shaman", "Chamana Madre"),
             "bishop": ("Guardian villager", "Aldeano guardián"), "knight": ("Wolfwalker on a wolf", "Wolfwalker sobre un lobo"),
             "rook": ("Wolfwalker defensive tower", "Estructura defensiva Wolfwalker"), "pawn": ("Wolf", "Lobo")},
    "villager": {"king": ("Villager king", "Aldeano rey"), "queen": ("Iron golem", "Gólem de hierro"),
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

OBSOLETE = ["piece.wolfwalkers.chess.white." + p for p in ("king", "queen", "bishop", "knight", "rook", "pawn")] + \
           ["piece.wolfwalkers.chess.black." + p for p in ("king", "queen", "bishop", "knight", "rook", "pawn")]

if __name__ == "__main__":
    lang_dir = pathlib.Path(sys.argv[1])
    for f in sorted(lang_dir.glob("*.json")):
        data = json.loads(f.read_text(encoding="utf-8"))
        add = EN if f.stem.startswith("en_") else ES
        # el texto de los bandos cambió (ahora lleva la cultura): se reescribe; las claves viejas se quitan
        stale = [k for k in OBSOLETE if k in data]
        for k in stale:
            del data[k]
        for k in ("screen.wolfwalkers.chess.side.white", "screen.wolfwalkers.chess.side.black"):
            data.pop(k, None)
        new = {k: v for k, v in add.items() if k not in data}
        if not new and not stale:
            print(f"= {f.name}: sin cambios")
            continue
        data.update(new)
        f.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"+ {f.name}: {len(new)} claves")
