"""Book of the Moon update (1.8.0): the new pages (24-31) and the corrected texts of pages 9, 16, 19, 22 and 23.

Run `python3 lang_book.py` from the project root, AFTER lang_extra.py / generate_pack_dialogues.py (those still carry the
old book texts and would overwrite these). It MERGES the keys into the language files and never removes anything, so it
can be run again. Spanish goes into es_es and is copied to the other Spanish variants; English goes into en_us.

Page order is defined in client/MoonBookScreen.java (each page names its own text key), so new pages can sit in the
middle of the book without renumbering the keys. A page has room for about 16 lines of ~20 characters: keep it short.
Run `python3 check_book_text.py` to check that every page fits.
"""
import json
import os
import shutil

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")

ES = {
    # corrected / extended pages
    "book.wolfwalkers.moon.9": "§lLa Aldea Salvaje§r\n\nSe genera en bosques, taigas y praderas, pero es rara. Búscala con:\n/locate structure wolfwalkers:wild_village\n\n8 oficios. De noche son lobos y defienden la aldea. Clic derecho: Hablar o Comerciar. Como lobo, mejores precios.",
    "book.wolfwalkers.moon.16": "§lManadas y necesidades§r\n\nLos lobos forman manadas: descansan, deambulan, aúllan y se defienden.\nTienen salud, hambre, sed, energía y compañía; si uno queda muy herido, recibirás un aviso.\nClic derecho con un cubo o botella de agua: bebe.",
    "book.wolfwalkers.moon.19": "§lVara de la Manada§r\n\nComo la vara de un pastor, enseña el camino: clic derecho al aire y verás un rastro de luz hacia el agua y la comida más cercanas; tus lobos con sed o hambre irán allí.\nToca el Tótem de la Sabiduría y luego a tus lobos para darles hogar. Shift + clic a un lobo lo libera.",
    "book.wolfwalkers.moon.22": "§lAldeas subterráneas§r\n\nBajo los pantanos y en las cuevas verdes y de goteo hay aldeas de adobe.\nTienen una plaza con el Tótem de la Sabiduría, un salón con canal, una sala del pesebre, jardines, casas y cobijos con camas de paja.",
    "book.wolfwalkers.moon.23": "§lHogar y saludos§r\n\nLos lobos vinculados aparecen en la pestaña Lobos del Tótem, con sus necesidades y dónde los viste por última vez. «Buscar» los hace brillar 15 s a través de las paredes; «A casa» los llama.\nAl volver, tus lobos te saludan.",
    # new pages
    "book.wolfwalkers.moon.24": "§lEl Guardia§r\n\nVigila las aldeas de caminantes lobo: doble de vida, doble de daño y armadura, y lucha en forma humana y de lobo.\nSi una aldea se queda sin guardia, a los 2 minutos llega otro.\nVende armaduras de lobo y flechas, y compra hierro.",
    "book.wolfwalkers.moon.25": "§lArmaduras de lobo§r\n\nSeis: cuero (se tiñe), cobre, hierro, oro, diamante y netherita.\nClic derecho a tu lobo para ponerla; con tijeras se quita. Se repara en el yunque con su material.\nLa de netherita sale de la de diamante en la mesa de herrería.",
    "book.wolfwalkers.moon.26": "§lAcabados§r\n\nLas plantillas de armadura de siempre decoran las armaduras de lobo en la mesa de herrería, con cualquier material.\nSe ven sobre el lobo y en el icono. Si el acabado es del mismo material que la armadura, se ve más oscuro.",
    "book.wolfwalkers.moon.27": "§lRuinas subterráneas§r\n\nMás raras que las aldeas de adobe: una plaza oscura con casas y salón vacíos, telarañas y un Tótem de la Sabiduría sin dueño.\nNadie las repuebla: reclámalas como tu guarida.",
    "book.wolfwalkers.moon.28": "§lConversar§r\n\nShift + clic derecho a un aldeano de una aldea normal: elige una pregunta (el día, novedades, el trabajo, el tiempo, los caminantes lobo).\nSu respuesta cambia con la hora, el clima y su oficio. Una charla amable le cae bien: pequeña rebaja. Clic derecho normal: comerciar.",
    "book.wolfwalkers.moon.29": "§lOpiniones§r\n\nCada aldeano piensa distinto de los caminantes lobo: hostil, receloso, dudoso, amistoso o devoto.\nEl hostil no comercia con un lobo y llama a los golems; el receloso huye y cobra más; el amistoso da descuento.",
    "book.wolfwalkers.moon.30": "§lPredicadores§r\n\nCada aldea tiene un Predicador del Odio y uno de la Compasión, y a veces uno de Ambos Caminos, que defiende un bando y luego el otro.\nInclinan a sus vecinos. Cerca de ellos, una barra muestra cuántos «no son malos» y cuántos «siguen al odio».",
    "book.wolfwalkers.moon.31": "§lAsaltos§r\n\nSi estás junto a 3 o más caminantes lobo, a veces llega un grupo de aldeanos furiosos. Ellos se transforman y pelean: defiéndelos.\nSi ganas: esmeraldas, diamantes, un libro encantado, un lobo u otro tesoro. Dura 5 min como mucho. Operadores: /wolfraid.",
}

EN = {
    "book.wolfwalkers.moon.9": "§lThe Wild Village§r\n\nGenerates in forests, taigas and meadows, but it is rare. Find it with:\n/locate structure wolfwalkers:wild_village\n\n8 jobs. At night they are wolves and defend the village. Right-click: Talk or Trade. Better prices as a wolf.",
    "book.wolfwalkers.moon.16": "§lPacks and needs§r\n\nWolves form packs: they rest, roam, howl and defend each other. Each has its own personality.\nThey have health, hunger, thirst, energy and company. If one is gravely wounded, you will be warned.\nRight-click with a bucket or water bottle: it drinks.",
    "book.wolfwalkers.moon.19": "§lPack Staff§r\n\nLike a shepherd's staff, it shows the way: right-click the air for a trail of light to the nearest water and food; thirsty or hungry wolves head there.\nTouch the Totem of Wisdom, then your wolves, to give them a home. Shift + click a wolf frees it.",
    "book.wolfwalkers.moon.22": "§lUnderground villages§r\n\nBeneath swamps and in lush and dripstone caves there are villages of adobe: adobe bricks and compacted adobe.\nThey have a plaza with the Totem of Wisdom, a hall with a canal, a nativity room, gardens, houses and dens with straw beds.",
    "book.wolfwalkers.moon.23": "§lHome and greetings§r\n\nBound wolves appear in the Wolves tab of the Totem, with their needs and where you last saw them. \"Find\" makes them glow for 15 s through walls; \"Home\" calls them back.\nWhen you return, your wolves greet you.",
    "book.wolfwalkers.moon.24": "§lThe Guard§r\n\nWatches over wolfwalker villages: double health, double damage and armor, and fights in human and wolf form.\nIf a village is left without a guard, another arrives after 2 minutes.\nSells wolf armor and arrows, and buys iron.",
    "book.wolfwalkers.moon.25": "§lWolf armor§r\n\nSix kinds: leather (dyeable), copper, iron, gold, diamond and netherite.\nRight-click your wolf to put it on; shears take it off. Repair it on an anvil with its material.\nNetherite comes from the diamond one at a smithing table.",
    "book.wolfwalkers.moon.26": "§lTrims§r\n\nThe usual armor trim templates decorate wolf armor at a smithing table, with any material.\nThey show on the wolf and on the icon. If the trim is the same material as the armor, it looks darker.",
    "book.wolfwalkers.moon.27": "§lUnderground ruins§r\n\nRarer than the adobe villages: a dark plaza with empty houses and hall, cobwebs and a Totem of Wisdom with no owner.\nNobody resettles them: claim one as your den.",
    "book.wolfwalkers.moon.28": "§lTalking§r\n\nShift + right-click a villager of an ordinary village: pick a question (the day, news, work, weather, wolfwalkers).\nTheir answer changes with the time, weather and job. A kind chat warms them up: a small discount. Plain right-click: trade.",
    "book.wolfwalkers.moon.29": "§lOpinions§r\n\nEvery villager thinks differently of wolfwalkers: hostile, wary, doubtful, friendly or devoted.\nThe hostile one won't trade with a wolf and calls the golems; the wary one runs away and charges more; the friendly one gives a discount.",
    "book.wolfwalkers.moon.30": "§lPreachers§r\n\nEvery village has a Preacher of Hate and one of Compassion, and sometimes one of Both Paths, who defends one side and then the other.\nThey sway their neighbours. Near them, a bar shows how many \"are not evil\" and how many \"follow hate\".",
    "book.wolfwalkers.moon.31": "§lRaids§r\n\nWhen you stand by 3 or more wolfwalkers, a band of furious villagers sometimes arrives. The wolfwalkers shift and fight: defend them.\nIf you win: emeralds, diamonds, an enchanted book, a wolf or other treasure. Lasts 5 min at most. Operators: /wolfraid.",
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
