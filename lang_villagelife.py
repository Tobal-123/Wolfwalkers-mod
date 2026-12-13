"""Texts of the village-life features (1.8.0): everyday conversation with villagers, the village-opinion bar, the
preacher of both paths and the raids on the wolfwalkers (first side quest).

Run `python3 lang_villagelife.py` from the project root: it MERGES these keys into the language files (it never removes
other keys, so it can be run again after any of the other generate_*.py scripts). Spanish goes into es_es and is copied
to the other Spanish variants (Minecraft only falls back to en_us); English goes into en_us.

The number of lines per group must match the constants of village/VillagerTalk.java (HELLO_LINES, DAY_LINES, ...).
"""
import json
import os
import shutil

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")

PERIODS = ["morning", "noon", "evening", "night"]
JOBS = ["armorer", "butcher", "cartographer", "cleric", "farmer", "fisherman", "fletcher", "leatherworker",
        "librarian", "mason", "nitwit", "none", "shepherd", "toolsmith", "weaponsmith"]


def spread(prefix, lines):
    return {f"{prefix}.{i}": text for i, text in enumerate(lines)}


# ------------------------------------------------------------------------------------------------ SPANISH
ES = {
    # conversation screen
    "screen.wolfwalkers.talk.day": "¿Qué tal el día?",
    "screen.wolfwalkers.talk.news": "¿Alguna novedad?",
    "screen.wolfwalkers.talk.work": "¿Cómo va el trabajo?",
    "screen.wolfwalkers.talk.weather": "¿Qué tal el tiempo?",
    "screen.wolfwalkers.talk.wolves": "¿Y los caminantes lobo?",
    "screen.wolfwalkers.talk.trade": "Comerciar",
    "screen.wolfwalkers.talk.leave": "Despedirse",
    "screen.wolfwalkers.talk.mood": "No son malos: %s %% · Siguen al odio: %s %%",
    "screen.wolfwalkers.talk.mood.unknown": "Aquí viven muy pocos vecinos para saber qué piensa la aldea.",
    "bossbar.wolfwalkers.mood": "Opinión de la aldea · No son malos: %s %% · Siguen al odio: %s %%",
    # preacher of both paths
    "entity.wolfwalkers.preacher_dual": "Predicador de Ambos Caminos",
    # raids
    "entity.wolfwalkers.raider": "Aldeano furioso",
    "quest.wolfwalkers.raid.title": "¡Asalto a la aldea!",
    "quest.wolfwalkers.raid.subtitle": "Misión secundaria: defiende a los caminantes lobo",
    "quest.wolfwalkers.raid.start": "Un grupo de aldeanos furiosos marcha contra los caminantes lobo de esta aldea. ¡Defiéndelos!",
    "quest.wolfwalkers.raid.bar": "Asalto a la aldea · aldeanos furiosos: %s",
    "quest.wolfwalkers.raid.win.title": "¡Aldea defendida!",
    "quest.wolfwalkers.raid.win.subtitle": "Misión secundaria completada",
    "quest.wolfwalkers.raid.win": "Los caminantes lobo te agradecen de corazón haberlos defendido.",
    "quest.wolfwalkers.raid.lose": "Los caminantes lobo han caído y los atacantes se marchan. La aldea queda en silencio.",
    "quest.wolfwalkers.raid.retreat": "Los aldeanos furiosos se retiran, pero volverán.",
    "quest.wolfwalkers.raid.reward.book": "Te regalan un libro encantado.",
    "quest.wolfwalkers.raid.reward.emeralds": "Te dan %s esmeraldas.",
    "quest.wolfwalkers.raid.reward.wolf": "Un lobo te elige y se queda a tu lado como compañero.",
    "quest.wolfwalkers.raid.reward.diamonds": "Te entregan %s diamantes.",
    "quest.wolfwalkers.raid.reward.gift": "Y como regalo especial de su comercio: %s × %s.",
    "command.wolfwalkers.raid.started": "El asalto ha comenzado.",
    "command.wolfwalkers.raid.busy": "Ya tienes un asalto en marcha (usa /wolfraid cancel).",
    "command.wolfwalkers.raid.nobody": "No hay caminantes lobo a menos de 64 bloques.",
    "command.wolfwalkers.raid.nospot": "No hay sitio libre donde puedan aparecer los atacantes.",
    "command.wolfwalkers.raid.cancelled": "Asaltos cancelados: %s",
}
ES.update(spread("opinion.wolfwalkers.preacher_dual", [
    "Unos dicen «bestias». Otros, «hermanos». ¿Y si antes de gritar escucháramos las dos voces?",
    "No os diré qué pensar, vecinos. Solo os pido que penséis.",
    "El miedo y la compasión caminan por la misma plaza. Elegid con cuál compartir el pan.",
    "He oído al que odia y al que perdona. Ambos tienen sus razones: veamos cuál pesa más.",
    "Ninguna verdad teme a una pregunta. Preguntad, vecinos, antes de juzgar.",
    "Cuando dos caminos se cruzan, el sabio se detiene a mirar los dos.",
]))
ES.update(spread("talk.wolfwalkers.hello", [
    "¡Buenas! ¿Qué te trae por aquí?",
    "Oh, hola. Siempre es bueno ver una cara amable.",
    "Mmm… ¿sí? Tengo un ratito, dime.",
    "¡Vaya, una visita! Pasa, pasa, no te quedes ahí parado.",
]))
ES.update(spread("talk.wolfwalkers.baby", [
    "¡Hmm! ¿Quieres jugar al escondite?",
    "Mi mamá dice que no hable con extraños. Pero tú pareces simpático.",
    "¡Ayer vi una mariposa enorme! Bueno, era de este tamaño… más o menos.",
    "¿Tienes galletas? ¿No? Bueno… ¿tienes pan?",
]))
_day = {
    "morning": ["Madrugué como siempre. El aire de la mañana es lo mejor del día.",
                "Bien, bien. El sol apenas sale y ya tengo la lista de pendientes llena.",
                "Con ganas de empezar. Un buen desayuno y estoy listo para todo."],
    "noon": ["Un día tranquilo, para qué mentir. Aunque ya me estoy muriendo de hambre.",
             "El sol está en lo alto y yo con la espalda hecha polvo, pero no me quejo.",
             "Todo va bien: poca gente, poco ruido y mucho trabajo. Así me gusta."],
    "evening": ["Ya casi se acaba el día. Se me pasó volando, la verdad.",
                "Cansado, pero contento. Un día bien aprovechado.",
                "Pronto a casa a cenar algo caliente. ¿Y tú, qué tal el tuyo?"],
    "night": ["¿A estas horas? Deberías estar a resguardo, los monstruos no perdonan.",
              "Qué día más largo… solo quiero acostarme en mi cama.",
              "De noche todo suena raro. Prefiero no asomar mucho la nariz."],
}
for i, name in enumerate(PERIODS):
    ES.update(spread(f"talk.wolfwalkers.day.{i}", _day[name]))
_weather = {
    "clear": ["Un cielo limpio, ideal para tender la ropa y no preocuparse de nada.",
              "Qué buen tiempo. Con días así hasta las cosechas crecen contentas."],
    "rain": ["Con esta lluvia al menos no hay que regar. Pero los pies siempre terminan mojados.",
             "Me gusta el sonido de la lluvia en el techo… desde adentro, claro."],
    "thunder": ["¡Esos truenos! Cada vez que retumban, se me encoge el corazón.",
                "Mejor no andar al aire libre con esta tormenta. Un rayo no distingue a nadie."],
    "snow": ["¡Nieva! Los niños no paran de hacer bolas de nieve. Yo, en cambio, busco la chimenea.",
             "Con esta nieve los caminos son un barrizal blanco. Abrígate bien."],
}
for name, lines in _weather.items():
    ES.update(spread(f"talk.wolfwalkers.weather.{name}", lines))
ES.update(spread("talk.wolfwalkers.news", [
    "Dicen que unos viajeros pasaron ayer por el camino, pero ninguno se quedó a comerciar.",
    "El pozo anda un poco bajo últimamente. Nada grave, pero conviene cuidar el agua.",
    "Hubo una discusión por unas gallinas que se escaparon. Ya aparecieron, para alivio de todos.",
    "Nada nuevo bajo el sol, por suerte. Las novedades suelen ser malas noticias.",
    "Dicen que las cosechas van a ser buenas este año. Ojalá no se echen a perder.",
    "Una vecina anda diciendo que vio luces raras en el bosque anoche.",
    "Están arreglando el tejado de una casa del fondo. Mucho martilleo desde temprano.",
    "El mercado estuvo animado hoy. Siempre hay alguien con algo que contar.",
]))
ES.update(spread("talk.wolfwalkers.news.golem", [
    "Menos mal que tenemos al gólem rondando. Se duerme uno más tranquilo.",
    "El gigante de hierro se pasa el día vigilando. Dicen que le gustan las amapolas, aunque nunca lo he visto sonreír.",
]))
ES.update(spread("talk.wolfwalkers.news.lonely", [
    "Cada vez somos menos por aquí. Echo de menos el bullicio de antes.",
    "La aldea se está quedando muy silenciosa. Ojalá lleguen vecinos nuevos.",
]))
_work_es = {
    "armorer": ["Entre el fuego y el yunque, no hay día que no huela a hierro caliente. Y me encanta.",
                "Una buena armadura salva vidas. Nunca ahorres en el peto, amigo."],
    "butcher": ["La carne fresca es mi negocio. El truco está en tratar bien al ganado.",
                "Hay quien arruga la nariz por mi oficio, pero todos vienen a mi puerta cuando huele a asado."],
    "cartographer": ["Dibujo mapas de lo que conozco y de lo que imagino. Cuidado: a veces son lo mismo.",
                     "Un mapa bien hecho es una promesa: te lleva y te trae. ¿Quieres comprar uno?"],
    "cleric": ["Mis pociones requieren paciencia. Un fallo y a fregar el suelo.",
               "Hay quien no cree en la magia. Hasta que le doy una poción de curación."],
    "farmer": ["Los cultivos no se cuidan solos. Si ves algo verde por aquí, seguro sudé por ello.",
               "Un buen trigal vale más que un cofre de oro. Aunque el oro no se lo comen los conejos."],
    "fisherman": ["Hoy los peces están tímidos. Pero la paciencia es mi mejor cebo.",
                  "El agua tiene sus secretos. Después de años lanzando la caña, apenas he aprendido algunos."],
    "fletcher": ["Una flecha bien emplumada vuela recta. Igual que una buena palabra dicha a tiempo.",
                 "Las plumas de gallina no son lo mejor, pero con buen pulso sirven. Ya me conoces."],
    "leatherworker": ["Curtir cuero huele fuerte, lo sé. Pero me da de comer y no me quejo.",
                      "Un buen abrigo de cuero te dura toda la vida. Cuídalo y él te cuidará a ti."],
    "librarian": ["Estoy en medio de un libro fascinante. Si pudiera, no saldría de la biblioteca.",
                  "Un buen libro encantado vale más que cualquier espada. El saber pesa menos y corta más."],
    "mason": ["Piedra a piedra se levanta todo. Las prisas solo hacen paredes torcidas.",
              "Esa fuente de la plaza la tallé yo. Si te fijas bien, tiene un detalle escondido."],
    "nitwit": ["¿Trabajo? Eh… yo… ¡me gusta mirar las nubes! ¿Cuenta eso?",
               "Tengo varios oficios en mente. Todavía no decido cuál. O sí. No me acuerdo."],
    "none": ["Ando sin oficio por ahora. Espero que me salga algo bueno… o que alguien ponga un atril.",
             "Sin trabajo fijo, pero con las manos libres para lo que haga falta."],
    "shepherd": ["Las ovejas son testarudas, pero buena compañía. Y la lana nunca falta.",
                 "Un buen día es cuando no hay que correr tras ninguna oveja fugitiva. Hoy no es uno de ellos."],
    "toolsmith": ["Una buena herramienta hace la mitad del trabajo. La otra mitad, bueno… es cosa tuya.",
                  "Pico, pala, hacha… todo pasa por mi yunque. Si algo se rompe, ya sabes dónde encontrarme."],
    "weaponsmith": ["Forjo para quien necesita defenderse, no para quien busca pelea. Hay diferencia.",
                    "El filo de una espada dice mucho de quien la forjó. Yo cuido el mío."],
}
for job in JOBS:
    ES.update(spread(f"talk.wolfwalkers.work.{job}", _work_es[job]))

# ------------------------------------------------------------------------------------------------ ENGLISH
EN = {
    "screen.wolfwalkers.talk.day": "How's your day?",
    "screen.wolfwalkers.talk.news": "Any news?",
    "screen.wolfwalkers.talk.work": "How's work?",
    "screen.wolfwalkers.talk.weather": "Nice weather?",
    "screen.wolfwalkers.talk.wolves": "About the wolfwalkers?",
    "screen.wolfwalkers.talk.trade": "Trade",
    "screen.wolfwalkers.talk.leave": "Say goodbye",
    "screen.wolfwalkers.talk.mood": "Not evil: %s %% · Follow the hatred: %s %%",
    "screen.wolfwalkers.talk.mood.unknown": "Too few neighbours live here to tell what the village thinks.",
    "bossbar.wolfwalkers.mood": "Village opinion · Not evil: %s %% · Follow the hatred: %s %%",
    "entity.wolfwalkers.preacher_dual": "Preacher of Both Paths",
    "entity.wolfwalkers.raider": "Furious Villager",
    "quest.wolfwalkers.raid.title": "Village under attack!",
    "quest.wolfwalkers.raid.subtitle": "Side quest: defend the wolfwalkers",
    "quest.wolfwalkers.raid.start": "A band of furious villagers is marching on the wolfwalkers of this village. Defend them!",
    "quest.wolfwalkers.raid.bar": "Village under attack · furious villagers: %s",
    "quest.wolfwalkers.raid.win.title": "Village defended!",
    "quest.wolfwalkers.raid.win.subtitle": "Side quest complete",
    "quest.wolfwalkers.raid.win": "The wolfwalkers thank you from the bottom of their hearts for defending them.",
    "quest.wolfwalkers.raid.lose": "The wolfwalkers have fallen and the attackers leave. The village falls silent.",
    "quest.wolfwalkers.raid.retreat": "The furious villagers withdraw, but they will be back.",
    "quest.wolfwalkers.raid.reward.book": "They give you an enchanted book.",
    "quest.wolfwalkers.raid.reward.emeralds": "They give you %s emeralds.",
    "quest.wolfwalkers.raid.reward.wolf": "A wolf chooses you and stays by your side as a companion.",
    "quest.wolfwalkers.raid.reward.diamonds": "They hand you %s diamonds.",
    "quest.wolfwalkers.raid.reward.gift": "And as a special gift from their wares: %s × %s.",
    "command.wolfwalkers.raid.started": "The raid has begun.",
    "command.wolfwalkers.raid.busy": "You already have a raid under way (use /wolfraid cancel).",
    "command.wolfwalkers.raid.nobody": "There are no wolfwalkers within 64 blocks.",
    "command.wolfwalkers.raid.nospot": "There is no free ground where the attackers could appear.",
    "command.wolfwalkers.raid.cancelled": "Raids cancelled: %s",
}
EN.update(spread("opinion.wolfwalkers.preacher_dual", [
    "Some say 'beasts'. Others say 'brothers'. What if, before shouting, we listened to both voices?",
    "I will not tell you what to think, neighbours. I only ask that you think.",
    "Fear and compassion walk the same square. Choose which one you share your bread with.",
    "I have heard the one who hates and the one who forgives. Both have their reasons: let us see which weighs more.",
    "No truth fears a question. Ask, neighbours, before you judge.",
    "When two paths cross, the wise stop to look at both.",
]))
EN.update(spread("talk.wolfwalkers.hello", [
    "Well met! What brings you here?",
    "Oh, hello. It's always good to see a friendly face.",
    "Hm... yes? I have a moment, go on.",
    "A visitor! Come in, come in, don't just stand there.",
]))
EN.update(spread("talk.wolfwalkers.baby", [
    "Hmm! Wanna play hide and seek?",
    "Mum says not to talk to strangers. But you seem nice.",
    "Yesterday I saw a huge butterfly! Well, it was about this big... maybe.",
    "Got any cookies? No? Well... got bread?",
]))
_day_en = {
    "morning": ["Up early, as always. Morning air is the best part of the day.",
                "Good, good. The sun has barely risen and my to-do list is already full.",
                "Raring to go. A good breakfast and I'm ready for anything."],
    "noon": ["A quiet day, to be honest. Though I'm already starving.",
             "The sun is high and my back is sore, but I won't complain.",
             "All is well: few people, little noise and plenty of work. Just how I like it."],
    "evening": ["The day is nearly over. It flew by, really.",
                "Tired, but happy. A day well spent.",
                "Soon I'll be home for something hot to eat. And you, how was yours?"],
    "night": ["At this hour? You should be indoors; monsters show no mercy.",
              "What a long day... I just want to lie down in my bed.",
              "Everything sounds strange at night. I'd rather not poke my nose out."],
}
for i, name in enumerate(PERIODS):
    EN.update(spread(f"talk.wolfwalkers.day.{i}", _day_en[name]))
_weather_en = {
    "clear": ["A clear sky: perfect for hanging out the washing and worrying about nothing.",
              "Lovely weather. On days like this even the crops grow happy."],
    "rain": ["At least this rain saves me the watering. Though my feet always end up wet.",
             "I like the sound of rain on the roof... from inside, of course."],
    "thunder": ["That thunder! Every time it rumbles my heart shrinks.",
                "Best not to be outdoors in this storm. Lightning plays no favourites."],
    "snow": ["It's snowing! The kids won't stop throwing snowballs. Me, I'm looking for the fireplace.",
             "With this snow the roads are a white mud pit. Wrap up warm."],
}
for name, lines in _weather_en.items():
    EN.update(spread(f"talk.wolfwalkers.weather.{name}", lines))
EN.update(spread("talk.wolfwalkers.news", [
    "They say some travellers passed along the road yesterday, but none stayed to trade.",
    "The well's been a bit low lately. Nothing serious, but best to be careful with the water.",
    "There was a row over some chickens that ran off. They turned up again, to everyone's relief.",
    "Nothing new under the sun, thankfully. News is usually bad news.",
    "They say the harvest will be good this year. Let's hope it doesn't spoil.",
    "A neighbour says she saw strange lights in the woods last night.",
    "They're mending a roof on the far side. Lots of hammering since early morning.",
    "The market was lively today. There's always someone with something to tell.",
]))
EN.update(spread("talk.wolfwalkers.news.golem", [
    "Thank goodness for the golem patrolling. One sleeps easier.",
    "The iron giant spends all day on watch. They say he likes poppies, though I've never seen him smile.",
]))
EN.update(spread("talk.wolfwalkers.news.lonely", [
    "There are fewer of us around here every day. I miss the bustle of before.",
    "The village is getting very quiet. I hope new neighbours arrive.",
]))
_work_en = {
    "armorer": ["Between the fire and the anvil, no day goes by without the smell of hot iron. I love it.",
                "Good armour saves lives. Never skimp on the chestplate, friend."],
    "butcher": ["Fresh meat is my business. The trick is treating the livestock well.",
                "Some wrinkle their nose at my trade, but everyone comes to my door when the roast smells good."],
    "cartographer": ["I draw maps of what I know and what I imagine. Careful: sometimes they're the same.",
                     "A well-made map is a promise: it takes you out and brings you back. Care to buy one?"],
    "cleric": ["My potions take patience. One slip and I'm mopping the floor.",
               "Some don't believe in magic. Until I hand them a healing potion."],
    "farmer": ["Crops don't tend themselves. If you see anything green around here, I surely sweated for it.",
               "A good wheat field is worth more than a chest of gold. Though rabbits don't eat gold."],
    "fisherman": ["The fish are shy today. But patience is my best bait.",
                  "Water keeps its secrets. After years of casting a line, I've learned only a few."],
    "fletcher": ["A well-feathered arrow flies straight. Just like a good word said in time.",
                 "Chicken feathers aren't the best, but with a steady hand they do. You know me."],
    "leatherworker": ["Tanning leather smells strong, I know. But it feeds me and I won't complain.",
                      "A good leather coat lasts a lifetime. Look after it and it will look after you."],
    "librarian": ["I'm in the middle of a fascinating book. If I could, I'd never leave the library.",
                  "A good enchanted book beats any sword. Knowledge weighs less and cuts deeper."],
    "mason": ["Stone by stone everything rises. Haste only makes crooked walls.",
              "I carved that fountain in the square. If you look closely, it has a hidden detail."],
    "nitwit": ["Work? Uh... I... I like looking at clouds! Does that count?",
               "I have several trades in mind. Haven't decided which yet. Or have I. I don't remember."],
    "none": ["No trade for now. I'm waiting for something good to turn up... or for someone to set up a lectern.",
             "No steady job, but my hands are free for whatever is needed."],
    "shepherd": ["Sheep are stubborn, but good company. And there's never a shortage of wool.",
                 "A good day is one where I don't have to chase a runaway sheep. Today isn't one of them."],
    "toolsmith": ["A good tool does half the work. The other half, well... that's up to you.",
                  "Pickaxe, shovel, axe... it all goes through my anvil. If something breaks, you know where to find me."],
    "weaponsmith": ["I forge for those who need to defend themselves, not for those looking for a fight. There's a difference.",
                    "The edge of a sword says a lot about whoever forged it. I take care of mine."],
}
for job in JOBS:
    EN.update(spread(f"talk.wolfwalkers.work.{job}", _work_en[job]))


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
