"""Texts of the reputation update (1.9.1): the reputation side bar, the "Mal de Ojo" effect, pages 31-33 of the Book of the Moon, the reactions of a village
that adores or despises the player, and the angry raids.

Run `python3 lang_reputation.py` from the project root: it MERGES these keys into the language files (it never removes
other keys, so it can be run again after any of the other generate_*.py / lang_*.py scripts). Spanish goes into es_es and
is copied to the other Spanish variants (Minecraft only falls back to en_us); English goes into en_us.

The number of lines per group must match the constants of village/ReputationEvents.java (REFUSE_LINES, GIFT_LINES).
"""
import json
import os
import shutil

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")

ES = {
    "effect.wolfwalkers.evil_eye": "Mal de Ojo",
    "reputation.wolfwalkers.hated.enter": "La aldea te desprecia. El Mal de Ojo cae sobre ti y los gólems te vigilan.",
    "reputation.wolfwalkers.adored.enter": "La aldea te adora: ofertas especiales, regalos y favores te esperan.",
    "reputation.wolfwalkers.refuse.0": "No te vendo nada. Largo de aquí.",
    "reputation.wolfwalkers.refuse.1": "¿Tú? Ni un trato contigo. Aléjate de mi puesto.",
    "reputation.wolfwalkers.refuse.2": "Mi gente ya sabe quién eres. No comercio con gente como tú.",
    "reputation.wolfwalkers.gift.line.0": "Toma, es un detalle. Te lo has ganado.",
    "reputation.wolfwalkers.gift.line.1": "Esto es de parte de todos nosotros. ¡Gracias por todo!",
    "reputation.wolfwalkers.gift.line.2": "Guárdalo, amigo. Es lo mínimo que puedo hacer.",
    "reputation.wolfwalkers.gift.line.3": "Para ti, que nunca nos has fallado.",
    "reputation.wolfwalkers.gift": "Regalo de agradecimiento: %s× %s",
    "quest.wolfwalkers.raid.angry": "Los aldeanos que te desprecian te han seguido hasta aquí. ¡Este asalto es por tu culpa!",
    "book.wolfwalkers.moon.31": "§lLa barra§r\n\nEn una aldea verás una barra en el borde derecho de la pantalla. Verde hacia arriba: te aceptan. Rojo hacia abajo: desconfían de ti. Sube con favores y charlas; baja si golpeas o matas aldeanos o a su gólem. Se mueve poco a poco.",
    "book.wolfwalkers.moon.32": "§lLos extremos§r\n\nCon la barra verde llena te hacen descuentos, te ofrecen un trato especial, te regalan cosas y te piden más favores. Con la roja llena caes bajo el Mal de Ojo, no comercian contigo, los gólems te atacan y recuperar su confianza cuesta el doble.",
    "book.wolfwalkers.moon.33": "§lAsaltos por mala fama§r\n\nSi eres Rechazado en alguna aldea, sus aldeanos enojados pueden seguirte hasta las aldeas de caminantes lobo y asaltarlas. Cuanto peor tu fama, más y antes llegan. Nunca hay dos asaltos a la vez, y ganar uno así no da recompensa.",
    "quest.wolfwalkers.raid.win.angry": "Los caminantes lobo están a salvo, pero no te deben nada: esta pelea la provocaste tú.",
}
EN = {
    "effect.wolfwalkers.evil_eye": "Evil Eye",
    "reputation.wolfwalkers.hated.enter": "The village despises you. The Evil Eye falls upon you and the golems are watching.",
    "reputation.wolfwalkers.adored.enter": "The village adores you: special offers, gifts and favours await.",
    "reputation.wolfwalkers.refuse.0": "I sell you nothing. Get out of here.",
    "reputation.wolfwalkers.refuse.1": "You? Not a deal with you. Stay away from my stall.",
    "reputation.wolfwalkers.refuse.2": "My people know who you are. I do not trade with your kind.",
    "reputation.wolfwalkers.gift.line.0": "Here, a small token. You have earned it.",
    "reputation.wolfwalkers.gift.line.1": "This is from all of us. Thank you for everything!",
    "reputation.wolfwalkers.gift.line.2": "Keep it, friend. It is the least I can do.",
    "reputation.wolfwalkers.gift.line.3": "For you, who have never let us down.",
    "reputation.wolfwalkers.gift": "Thank-you gift: %s× %s",
    "quest.wolfwalkers.raid.angry": "The villagers who despise you have followed you here. This raid is your doing!",
    "book.wolfwalkers.moon.31": "§lThe bar§r\n\nIn a village a bar appears on the right edge of the screen. Green upwards: they accept you. Red downwards: they distrust you. It rises with favours and chats; it falls if you hit or kill villagers or their golem. It moves gradually.",
    "book.wolfwalkers.moon.32": "§lThe extremes§r\n\nWith the green bar full you get discounts, a special trade, gifts and more requests for favours. With the red bar full you fall under the Evil Eye, nobody trades with you, the golems attack and winning back their trust costs twice as much.",
    "book.wolfwalkers.moon.33": "§lRaids for a bad name§r\n\nIf you are an Outcast in some village, its angry villagers may follow you to the wolfwalkers' villages and raid them. The worse your name, the more of them and the sooner. Never two raids at once, and winning one of these earns no reward.",
    "quest.wolfwalkers.raid.win.angry": "The wolfwalkers are safe, but they owe you nothing: you brought this fight upon them.",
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
