"""Texts of the village-favours update (1.9.0): children who answer what they are asked, in their own voice, the
"Can I help you?" favours with their villagers, standing in the village included, and pages 24-30 of the Book of the Moon.

Run `python3 lang_villagefavors.py` from the project root: it MERGES these keys into the language files (it never removes
other keys except the four obsolete `talk.wolfwalkers.baby.N` lines of 1.8.0, so it can be run again after any of the
other generate_*.py / lang_*.py scripts). Spanish goes into es_es and is copied to the other Spanish variants (Minecraft
only falls back to en_us); English goes into en_us.

The number of lines per group must match the constants of village/KidTalk.java and village/VillagerFavors.java.

CHILDREN (village/KidTalk.java)
  Two ages: a TODDLER (first half of childhood, "tot": short words, repeats itself) and a CHILD ("kid", full sentences).
  Four personalities for the children, fixed per child: curious, shy, playful, bold.
  talk.wolfwalkers.kid.hello.<voice>.<0-1>          talk.wolfwalkers.tot.hello.<0-1>
  talk.wolfwalkers.kid.day.<period 0-3>.<voice>     talk.wolfwalkers.tot.day.<period 0-3>
  talk.wolfwalkers.kid.news.<voice>.<0-2>           talk.wolfwalkers.tot.news.<0-1>
  talk.wolfwalkers.kid.news.golem|lonely.<0-1>
  talk.wolfwalkers.kid.work.<voice>.<0-1>           talk.wolfwalkers.tot.work.<0-1>
  talk.wolfwalkers.kid.weather.<kind>.<voice>       talk.wolfwalkers.tot.weather.<kind>
  talk.wolfwalkers.kid.wolves.<opinion 0-4>.<0-1>   talk.wolfwalkers.tot.wolves.<0-2>
  talk.wolfwalkers.kid.favor.<voice>                talk.wolfwalkers.tot.favor

FAVOURS (village/VillagerFavors.java): favor.wolfwalkers.*, by the villager's opinion of wolfwalkers 0 (hostile) .. 4 (devoted).
"""
import json
import os
import shutil

LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src", "main", "resources", "assets", "wolfwalkers", "lang")

VOICES = ["curious", "shy", "playful", "bold"]
KINDS = ["clear", "rain", "thunder", "snow"]
OBSOLETE = [f"talk.wolfwalkers.baby.{i}" for i in range(4)]


def spread(prefix, lines):
    return {f"{prefix}.{i}": text for i, text in enumerate(lines)}


def by_voice(prefix, table):
    """table: {voice: [lines]} -> prefix.<voice>.<i>"""
    out = {}
    for voice in VOICES:
        out.update(spread(f"{prefix}.{voice}", table[voice]))
    return out


def single(prefix, table, order):
    """table: {voice: line} -> prefix.<order item>.<voice> for every item of order (a list of lines per voice)."""
    out = {}
    for i, name in enumerate(order):
        for voice in VOICES:
            out[f"{prefix}.{name}.{voice}"] = table[voice][i]
    return out


# ================================================================================================ SPANISH
ES = {
    # ---- conversation screen
    "screen.wolfwalkers.talk.favor": "¿Puedo ayudarte?",
    "screen.wolfwalkers.talk.favor.report": "Sobre tu encargo",
    "screen.wolfwalkers.talk.standing": "Tu reputación aquí: %s (%s)",
    "screen.wolfwalkers.talk.standing.0": "Rechazado",
    "screen.wolfwalkers.talk.standing.1": "Mal visto",
    "screen.wolfwalkers.talk.standing.2": "Forastero",
    "screen.wolfwalkers.talk.standing.3": "Conocido",
    "screen.wolfwalkers.talk.standing.4": "Apreciado",
    "screen.wolfwalkers.talk.standing.5": "Querido",
    # ---- favours: messages to the player
    "favor.wolfwalkers.dir.north": "norte",
    "favor.wolfwalkers.dir.south": "sur",
    "favor.wolfwalkers.dir.east": "este",
    "favor.wolfwalkers.dir.west": "oeste",
    "favor.wolfwalkers.progress": "Encargo: %3$s %1$s/%2$s",
    "favor.wolfwalkers.hunt_done": "Encargo cumplido: vuelve con el aldeano para contárselo.",
    "favor.wolfwalkers.message_done": "Recado entregado: vuelve con quien te lo encargó.",
    "favor.wolfwalkers.reward": "Reputación en la aldea %1$s · Esmeraldas: %2$s",
    "favor.wolfwalkers.reward.none": "Reputación en la aldea %s",
    "favor.wolfwalkers.standing.change": "Reputación en la aldea %s",
    "favor.wolfwalkers.spread": "La voz corre: algunos vecinos hablan mejor de los caminantes lobo.",
    "favor.wolfwalkers.bad_name": "Tus actos dejan mal a los caminantes lobo.",
    # ---- favours: what the villager says
    "favor.wolfwalkers.busy": "Ya llevas encargos de sobra. Termina alguno y hablamos.",
    "favor.wolfwalkers.softened.1": "Y… quizá no todos los tuyos sean como yo pensaba. Quizá.",
    "favor.wolfwalkers.softened.2": "Empiezo a pensar que me equivoqué con los caminantes lobo.",
    "favor.wolfwalkers.softened.3": "Sabes, los caminantes lobo no me parecen tan malos viendo cómo eres tú.",
    "favor.wolfwalkers.softened.4": "Defenderé a los caminantes lobo ante quien haga falta. Te lo has ganado.",
    "favor.wolfwalkers.message.remind.0": "¿Ya hablaste con el %1$s de hacia el %2$s? Cuando lo hagas, vuelve.",
    "favor.wolfwalkers.message.reply.cold": "Hm. Recado recibido. Ya puedes irte.",
}
# the villager's voice by opinion: 0 hostile, 1 wary, 2 doubtful, 3 friendly, 4 devoted
_intro_es = [
    ["Hmph. No me fío de gente como tú, pero esto no puede esperar:",
     "Si de verdad quieres ayudar… demuéstralo con esto:"],
    ["Mira, no sé qué pensar de ti, pero me vendría bien una mano.",
     "No te prometo nada, pero hay algo en lo que podrías ayudarme."],
    ["Pues ahora que lo dices, hay algo en lo que podrías ayudarme.",
     "Ya que preguntas, una mano no me vendría mal."],
    ["¡Qué amable por preguntar! Justo buscaba a alguien de confianza.",
     "¡Claro que sí! Eres muy amable por ofrecerte."],
    ["¡Para ti, siempre! Hay algo que me haría un favor enorme.",
     "¡Qué alegría verte! Si no es mucho pedir, necesito una mano."],
]
_thanks_es = [
    ["…Hmph. Esto me sirve. No esperaba que lo hicieras de verdad.",
     "Está hecho. No lo olvidaré… aunque tampoco prometo nada."],
    ["Vaya, lo has hecho. Quizá me equivoqué un poco contigo.",
     "Gracias. No pensé que cumplirías."],
    ["Gracias, de verdad. Me has ahorrado un buen apuro.",
     "Buen trabajo. Se agradece."],
    ["¡Mil gracias! Eres un gran vecino.",
     "¡Qué alivio! Sabía que podía contar contigo."],
    ["¡Eres un tesoro! Esta aldea tiene suerte de que existas.",
     "¡Gracias, amigo! Siempre cumples."],
]
_no_es = [
    ["No necesito nada de ti. Ni de los tuyos.",
     "Vete. No quiero deberte favores."],
    ["Ahora mismo no. Ya veremos más adelante.",
     "No sé… no me fío. Quizá otro día."],
    ["Hoy no se me ocurre nada. Pregunta otro día.",
     "Por ahora lo tengo todo controlado."],
    ["Ahora mismo estoy bien, pero gracias por preguntar.",
     "Hoy nada, amigo. ¡Pero ya te avisaré!"],
    ["¡Qué amable eres! Pero hoy lo tengo todo. Vuelve mañana.",
     "Hoy no hace falta, pero me alegra que te ofrezcas."],
]
for _i in range(5):
    ES.update(spread(f"favor.wolfwalkers.intro.{_i}", _intro_es[_i]))
    ES.update(spread(f"favor.wolfwalkers.thanks.{_i}", _thanks_es[_i]))
    ES.update(spread(f"favor.wolfwalkers.no.{_i}", _no_es[_i]))
ES.update(spread("favor.wolfwalkers.fetch.ask", [
    "Necesito %1$s × %2$s. ¿Podrías traérmelos?",
    "Ando escaso de %2$s: me hacen falta %1$s. Tráelos cuando puedas.",
    "Si consigues %1$s × %2$s, me sacarías de un buen apuro.",
]))
ES.update(spread("favor.wolfwalkers.hunt.ask", [
    "Han estado rondando por aquí. ¿Podrías encargarte de %1$s × %2$s?",
    "No duermo tranquilo con tantos sueltos. Acaba con %1$s × %2$s cerca de la aldea y te lo agradeceré.",
    "Necesito a alguien con valor para ocuparse de %1$s × %2$s. Que sea por los alrededores.",
]))
ES.update(spread("favor.wolfwalkers.message.ask", [
    "Ve a decirle al %1$s de hacia el %2$s, a unos %3$s bloques, que se le enfría la cena. Luego vuelve y me cuentas.",
    "Pasa por donde el %1$s, hacia el %2$s (a unos %3$s bloques), y dile que mañana hay reunión en la plaza. Vuelve a avisarme.",
    "¿Podrías llevarle un recado al %1$s que vive hacia el %2$s, a unos %3$s bloques? Que no olvide lo que hablamos. Luego vuelve.",
]))
ES.update(spread("favor.wolfwalkers.fetch.remind", [
    "Aún necesito %1$s × %2$s. Llevas %3$s.",
    "Todavía no alcanza: necesito %1$s × %2$s en total y tienes %3$s.",
]))
ES.update(spread("favor.wolfwalkers.hunt.remind", [
    "Todavía quedan %1$s × %2$s por ahí fuera.",
    "Aún no estoy tranquilo: faltan %1$s × %2$s.",
]))
ES.update(spread("favor.wolfwalkers.message.reply", [
    "¿De su parte? Gracias por avisarme. Dile que ya lo sé.",
    "¡Qué amable! Dile que no se preocupe, allí estaré.",
    "Recado recibido. Dile que gracias, y que me debe una.",
]))
ES.update(spread("favor.wolfwalkers.later", [
    "Ahora no. Vuelve dentro de un rato y vemos si hay algo.",
    "Todavía no he pensado en nada. Pásate más tarde.",
    "Dame un rato y vuelve a preguntar más tarde.",
]))
ES.update(spread("favor.wolfwalkers.outcast", [
    "Después de lo que hiciste, no voy a confiarte nada.",
    "Aléjate. Por aquí todavía se acuerdan de lo que hiciste.",
]))
ES.update(spread("favor.wolfwalkers.expired", [
    "Ya lo arreglé yo mismo. Será otra vez.",
    "Se acabó el tiempo… Qué le vamos a hacer.",
]))

# ---- children, Spanish
ES.update(by_voice("talk.wolfwalkers.kid.hello", {
    "curious": ["¡Hola! ¿De dónde vienes? ¿Está lejos? ¿Hay dragones por allá?",
                "¡Un forastero! Tengo mil preguntas. ¿Qué llevas en esa mochila?"],
    "shy": ["H-hola… Mi mamá dice que no hable con desconocidos. Pero tú no das miedo.",
            "Eh… hola. ¿Me hablabas a mí?"],
    "playful": ["¡Hola, hola, hola! ¿Juegas conmigo? ¡Prometo no hacer trampas! (A veces.)",
                "¡Te pillé! … Ah, no, estabas parado. ¡Hola igual!"],
    "bold": ["¡Alto! Soy el guardián de esta calle. Puedes pasar… por esta vez.",
             "Hola. No me das miedo, ¿eh? Ya casi soy mayor."],
}))
ES.update(spread("talk.wolfwalkers.tot.hello", [
    "¡Ola! ¿Tú quién? ¿Tú quién eres?",
    "¡Mira, mira! ¡Un palito! ¿Tú quieres palito?",
]))
ES.update(single("talk.wolfwalkers.kid.day", {
    # morning, midday, evening, night
    "curious": ["¡Bien! Me levanté temprano para ver salir el sol. ¿Por qué sale siempre por el mismo lado?",
                "Bien. Estuve contando hormigas toda la mañana: ¡van en fila y nunca se pelean! ¿Cómo lo hacen?",
                "Bien, pero ya se hace tarde. ¿Has visto que el cielo se pone naranja? ¿Quién lo pinta?",
                "Debería estar durmiendo… Pero oigo ruidos raros y quiero saber qué son. ¿Tú sabes?"],
    "shy": ["Bien… Estaba medio dormido. Me da vergüenza bostezar delante de ti.",
            "Normal… Estoy en la sombra, mirando. Mirar es lo que mejor se me da.",
            "Bien… Ya quiero volver a casa. Allí me siento más tranquilo.",
            "Mal… No me gusta cuando oscurece. ¿Me acompañas hasta la puerta? Solo un poquito."],
    "playful": ["¡Genial! Ya corrí dos vueltas a la plaza y todavía no me ha pillado nadie.",
                "¡Súper! Jugamos al escondite y nadie me encontró. Bueno… creo que ni me buscaron. ¡Pero gané!",
                "¡Genial, pero estoy cansadísimo! Aun así, ¿una carrerita hasta el pozo? Tú sales primero.",
                "¡Bien! ¡Qué emocionante estar fuera de noche! … Pero si mamá me ve, me regaña."],
    "bold": ["¡De maravilla! Hoy voy a hacer algo muy valiente. Aún no sé qué, pero será enorme.",
             "Genial. Espanté a una gallina yo solo. Casi me picotea, pero no me asusté.",
             "Fue un día de héroe. Estoy sucio hasta las orejas, y eso significa que fue un buen día.",
             "No tengo miedo a la oscuridad. Casi nada. Bueno… ¿puedes mirar si hay algo detrás de ese arbusto?"],
}, [0, 1, 2, 3]))
ES.update(spread("talk.wolfwalkers.tot.day", [
    "¡Dia! Yo comí… ¡pan! ¡Ñam, ñam!",
    "Yo jugué con tierra. ¡Mucha tierra! Mamá dijo: ¡puaj!",
    "Yo sueño… un poquito. Mira, bostezo. Aaah.",
    "Está oscuro… Yo quiero mamá. ¿Tú tienes mamá?",
]))
ES.update(by_voice("talk.wolfwalkers.kid.news", {
    "curious": ["¡Sí! Encontré un escarabajo con cuernos. Casi lo guardo en un frasco, pero lo dejé ir. ¡Casi!",
                "Dicen que pasó un mercader con una llama. ¡Una llama de verdad! ¿Tú has visto alguna?",
                "Los mayores hablan bajito del bosque y se callan cuando me acerco. ¿Tú sabes por qué?"],
    "shy": ["Eh… la gallina de la esquina puso un huevo enorme. Lo vi yo solo. Nadie más lo sabe.",
            "Nada… bueno, el herrero estornudó tan fuerte que se asustó hasta el gato. Me reí por dentro.",
            "Hoy un gato me dejó acariciarle. Es la mejor noticia del mundo… para mí."],
    "playful": ["¡Sí! ¡Se escapó una oveja y medio pueblo corrió detrás! ¡Fue lo mejor del día!",
                "¡Hay barro nuevo junto al camino! Es perfecto para chapotear. No se lo digas a mi mamá.",
                "¡Inventé un juego nuevo: «el suelo es lava»! ¡Es peligrosísimo! ¿Quieres jugar?"],
    "bold": ["Ayer vi un zombi a lo lejos… y no salí corriendo. Bueno, caminé muy rápido hacia otro lado.",
             "Voy a ser guardián cuando crezca. Ya entreno con un palo. Es peligrosísimo, no te acerques.",
             "Salté la cerca de las vacas yo solo. Sin ayuda. La vaca ni se enteró."],
}))
ES.update(spread("talk.wolfwalkers.kid.news.golem", [
    "¡El gigante de hierro me dejó tocarle el brazo! Estaba frío y duro. Me dio un poco de miedo… ¡y mucha emoción!",
    "El gigante de hierro nunca duerme, ¿lo sabías? Por eso en mi calle nadie tiene miedo de noche. Bueno, casi nadie.",
]))
ES.update(spread("talk.wolfwalkers.kid.news.lonely", [
    "Antes había más niños para jugar. Ahora me aburro un poco. ¿Quieres ser mi amigo?",
    "Hay poca gente en la aldea. Ya casi no tengo con quién jugar al escondite… Mamá dice que vendrán más.",
]))
ES.update(spread("talk.wolfwalkers.tot.news", [
    "¡Pollito! Yo vi pollito. ¡Pío, pío!",
    "¡Mira! ¡Una mariposa! … Se fue. Adiós, mariposa.",
]))
ES.update(by_voice("talk.wolfwalkers.kid.work", {
    "curious": ["¿Trabajo? Yo todavía no trabajo, solo pregunto. Mamá dice que preguntar cansa más que cargar cubos.",
                "Ayudo a los mayores y así aprendo cómo se hace todo. ¡Algún día tendré un oficio interesantísimo!"],
    "shy": ["Yo… todavía no trabajo. Solo ayudo a barrer, y casi nadie me ve.",
            "Mamá dice que mi trabajo es crecer. Es difícil. Hay que comer verduras."],
    "playful": ["¡Mi trabajo es jugar! Soy el mejor de la aldea. También me toca barrer, pero eso lo hago… después.",
                "Hoy me tocó llevar un cubo, pero se me cayó y el agua salió corriendo. ¡Fue divertidísimo! Mamá no opinó lo mismo."],
    "bold": ["Soy casi aprendiz. Hoy cargué un saco de trigo yo solo… bueno, medio saco.",
             "Cuando sea mayor, seré el mejor en mi oficio. Aún no he elegido cuál, pero seré el mejor."],
}))
ES.update(spread("talk.wolfwalkers.tot.work", [
    "¿Tabajo? Yo no. Yo juego. ¡Juego!",
    "Papá trabaja. Yo ayudo. ¡Mira, mi escoba!",
]))
ES.update(single("talk.wolfwalkers.kid.weather", {
    # clear, rain, thunder, snow
    "curious": ["¡Hoy se ve todo el cielo! ¿Qué hay detrás del azul? ¿Y de qué están hechas las nubes?",
                "¡Llueve! ¿De dónde sale tanta agua? ¿Y adónde se va después?",
                "¡Qué ruido! ¿Los truenos son una pelea de nubes? ¿Quién gana?",
                "¿Has visto la nieve? Creo que es agua dormida. ¿Se despierta si la calientas?"],
    "shy": ["Hace sol… Me gusta quedarme en un rincón soleado, tranquilito.",
            "Me gusta la lluvia desde dentro, escuchando el techo. Fuera me mojo y me pongo triste.",
            "T-tengo miedo del trueno… ¿Puedo quedarme cerquita de ti un ratito?",
            "Hace mucho frío… pero la nieve es bonita, tan callada…"],
    "playful": ["¡Hace un sol buenísimo para correr! ¿A que sí? ¡Corre conmigo!",
                "¡Lluvia, charcos! ¡Saltar, saltar! … Mamá dice que no. Pero un poquito sí.",
                "¡Bum! ¡Otra vez bum! ¡Es como un tambor gigante! … Bueno, un poquito de miedo también.",
                "¡Nieve! ¡Bolas de nieve! ¡Te toca a ti! … ¡Perdón, ya la lancé!"],
    "bold": ["Un día perfecto para explorar más allá de la cerca. Pero no se lo cuentes a mamá.",
             "La lluvia no me da miedo. Puedo salir sin capa. Aunque… quizá estornude un poco después.",
             "¡No me asustan los truenos! Es solo ruido. Pero tú tápate los oídos por si acaso, ¿eh?",
             "La nieve no da frío si eres valiente. Mira: no tiemblo. … ¿Se nota que tiemblo?"],
}, KINDS))
for _kind, _text in zip(KINDS, ["¡Sol! ¡Hola, sol!", "¡Agua! ¡Agua del cielo! Chof, chof.", "¡Bum! ¡Bum! ¡Mamá!",
                                "¡Blanco! ¡Frío! ¡Mira, todo blanco!"]):
    ES[f"talk.wolfwalkers.tot.weather.{_kind}"] = _text
_wolves_es = [
    ["Mi papá dice que los caminantes lobo son malos. Pero yo nunca vi uno. ¿Tú sí?",
     "Dicen que se convierten en lobo y muerden. Mamá me dice que me aleje… pero ¿por qué muerden?"],
    ["Los mayores dicen que hay que tener cuidado con ellos. Yo tengo cuidado… de lejos.",
     "Una vez vi un lobo grande entre los árboles y salí corriendo. Mamá dice que a lo mejor era… otra cosa."],
    ["Hmm, no sé. Unos dicen que son malos y otros que no. Los mayores nunca se ponen de acuerdo.",
     "¿Los caminantes lobo? Son como de cuento, ¿no? Pero a veces los cuentos son de verdad."],
    ["Mi mamá dice que son buenos. Yo quiero ver uno. ¿Me lo presentas?",
     "Me contaron que cuidan el bosque. Si cuidan el bosque, deben ser como guardianes."],
    ["¡Me encantan! De mayor quiero ser caminante lobo. ¡Auuu! ¿Lo hago bien?",
     "Una vez soñé que corría con una manada. Despertarme fue lo peor del día."],
]
for _i, _lines in enumerate(_wolves_es):
    ES.update(spread(f"talk.wolfwalkers.kid.wolves.{_i}", _lines))
ES.update(spread("talk.wolfwalkers.tot.wolves", [
    "¿Lobo? ¡Miedo! Mamá dice… ¡miedo!",
    "Lobito hace auuu. ¿Verdad? ¡Auuu!",
    "¡Lobito! ¡Lobito bonito! ¡Quiero abrazo!",
]))
for _voice, _text in zip(VOICES, [
        "¿Ayudarme? Yo todavía no tengo encargos, solo preguntas. Pregúntale a un mayor: ellos siempre necesitan cosas.",
        "Eh… yo no… los encargos los dan los mayores. Pregúntales a ellos, por favor.",
        "¡Sí! Ayúdame a… ¡a jugar! Para cosas serias, pregunta a los mayores.",
        "¡Yo no necesito ayuda, yo ayudo a todos! Pero si buscas trabajo de verdad, habla con un adulto."]):
    ES[f"talk.wolfwalkers.kid.favor.{_voice}"] = _text
ES["talk.wolfwalkers.tot.favor"] = "¿Ayuda? ¡Mamá ayuda! Tú pregunta a mamá."

# ================================================================================================ ENGLISH
EN = {
    "screen.wolfwalkers.talk.favor": "Can I help?",
    "screen.wolfwalkers.talk.favor.report": "About your errand",
    "screen.wolfwalkers.talk.standing": "Your standing here: %s (%s)",
    "screen.wolfwalkers.talk.standing.0": "Outcast",
    "screen.wolfwalkers.talk.standing.1": "Frowned upon",
    "screen.wolfwalkers.talk.standing.2": "Stranger",
    "screen.wolfwalkers.talk.standing.3": "Acquaintance",
    "screen.wolfwalkers.talk.standing.4": "Esteemed",
    "screen.wolfwalkers.talk.standing.5": "Beloved",
    "favor.wolfwalkers.dir.north": "north",
    "favor.wolfwalkers.dir.south": "south",
    "favor.wolfwalkers.dir.east": "east",
    "favor.wolfwalkers.dir.west": "west",
    "favor.wolfwalkers.progress": "Errand: %3$s %1$s/%2$s",
    "favor.wolfwalkers.hunt_done": "Errand complete: go back and tell the villager.",
    "favor.wolfwalkers.message_done": "Message delivered: go back to whoever sent you.",
    "favor.wolfwalkers.reward": "Village standing %1$s · Emeralds: %2$s",
    "favor.wolfwalkers.reward.none": "Village standing %s",
    "favor.wolfwalkers.standing.change": "Village standing %s",
    "favor.wolfwalkers.spread": "Word gets around: some neighbours speak better of wolfwalkers.",
    "favor.wolfwalkers.bad_name": "Your actions give wolfwalkers a bad name.",
    "favor.wolfwalkers.busy": "You're already carrying plenty of errands. Finish one and we'll talk.",
    "favor.wolfwalkers.softened.1": "And… maybe not everyone of your kind is what I thought. Maybe.",
    "favor.wolfwalkers.softened.2": "I'm starting to think I was wrong about wolfwalkers.",
    "favor.wolfwalkers.softened.3": "You know, wolfwalkers don't seem so bad when I see how you are.",
    "favor.wolfwalkers.softened.4": "I'll stand up for the wolfwalkers before anyone who needs to hear it. You've earned that.",
    "favor.wolfwalkers.message.remind.0": "Have you spoken to the %1$s to the %2$s yet? Come back once you have.",
    "favor.wolfwalkers.message.reply.cold": "Hm. Message received. You can go now.",
}
_intro_en = [
    ["Hmph. I don't trust your kind, but this can't wait:",
     "If you really want to help… prove it with this:"],
    ["Look, I don't know what to make of you, but I could use a hand.",
     "I'm not promising anything, but there is something you could help with."],
    ["Well, now that you mention it, there is something you could help me with.",
     "Now that you ask, a hand would be welcome."],
    ["How kind of you to ask! I was just looking for someone I can trust.",
     "Of course! It's so good of you to offer."],
    ["For you, always! There's something that would be a huge favour.",
     "What a joy to see you! If it's not too much to ask, I need a hand."],
]
_thanks_en = [
    ["…Hmph. This will do. I didn't expect you to actually do it.",
     "It's done. I won't forget it… though I'm not promising anything."],
    ["Well, you did it. Maybe I was a bit wrong about you.",
     "Thank you. I didn't think you'd follow through."],
    ["Thanks, really. You've saved me a lot of trouble.",
     "Good work. It's appreciated."],
    ["Thanks a million! You're a great neighbour.",
     "What a relief! I knew I could count on you."],
    ["You're a treasure! This village is lucky to have you.",
     "Thank you, friend! You always deliver."],
]
_no_en = [
    ["I don't need anything from you. Or your people.",
     "Go away. I don't want to owe you favours."],
    ["Not right now. We'll see later.",
     "I don't know… I don't trust you. Maybe another day."],
    ["Nothing comes to mind today. Ask another day.",
     "I have everything under control for now."],
    ["I'm fine right now, but thanks for asking.",
     "Nothing today, friend! But I'll let you know."],
    ["How kind of you! But I've got it all today. Come back tomorrow.",
     "Not needed today, but I'm glad you offered."],
]
for _i in range(5):
    EN.update(spread(f"favor.wolfwalkers.intro.{_i}", _intro_en[_i]))
    EN.update(spread(f"favor.wolfwalkers.thanks.{_i}", _thanks_en[_i]))
    EN.update(spread(f"favor.wolfwalkers.no.{_i}", _no_en[_i]))
EN.update(spread("favor.wolfwalkers.fetch.ask", [
    "I need %1$s × %2$s. Could you bring them to me?",
    "I'm running short of %2$s: I need %1$s. Bring them when you can.",
    "If you could get me %1$s × %2$s, you'd get me out of a tight spot.",
]))
EN.update(spread("favor.wolfwalkers.hunt.ask", [
    "They've been prowling around here. Could you take care of %1$s × %2$s?",
    "I can't sleep with so many of them loose. Get rid of %1$s × %2$s near the village and I'll be grateful.",
    "I need somebody with courage to deal with %1$s × %2$s. Somewhere around here.",
]))
EN.update(spread("favor.wolfwalkers.message.ask", [
    "Go and tell the %1$s to the %2$s, about %3$s blocks away, that their supper is getting cold. Then come back and tell me.",
    "Stop by the %1$s to the %2$s (about %3$s blocks) and tell them there's a meeting in the square tomorrow. Come back and let me know.",
    "Could you take a message to the %1$s who lives to the %2$s, about %3$s blocks away? Tell them not to forget what we talked about. Then come back.",
]))
EN.update(spread("favor.wolfwalkers.fetch.remind", [
    "I still need %1$s × %2$s. You're carrying %3$s.",
    "Not enough yet: I need %1$s × %2$s in total and you have %3$s.",
]))
EN.update(spread("favor.wolfwalkers.hunt.remind", [
    "There are still %1$s × %2$s out there.",
    "I won't rest easy yet: %1$s × %2$s to go.",
]))
EN.update(spread("favor.wolfwalkers.message.reply", [
    "Oh, from them? Thanks for letting me know. Tell them I already know.",
    "How kind! Tell them not to worry, I'll be there.",
    "Message received. Tell them thanks, and that they owe me one.",
]))
EN.update(spread("favor.wolfwalkers.later", [
    "Not now. Come back in a while and we'll see if there's something.",
    "I haven't thought of anything yet. Drop by later.",
    "Give me a while and ask again later.",
]))
EN.update(spread("favor.wolfwalkers.outcast", [
    "After what you did, I won't trust you with anything.",
    "Stay away. People here still remember what you did.",
]))
EN.update(spread("favor.wolfwalkers.expired", [
    "I've sorted it out myself. Another time.",
    "Time's up… What can you do.",
]))

# ---- children, English
EN.update(by_voice("talk.wolfwalkers.kid.hello", {
    "curious": ["Hello! Where are you from? Is it far? Are there dragons there?",
                "A stranger! I've got a thousand questions. What's in that backpack?"],
    "shy": ["H-hello… Mum says I shouldn't talk to strangers. But you don't look scary.",
            "Um… hi. Were you talking to me?"],
    "playful": ["Hi, hi, hi! Will you play with me? I promise not to cheat! (Sometimes.)",
                "Got you! … Oh, no, you were standing still. Hello anyway!"],
    "bold": ["Halt! I'm the guardian of this street. You may pass… this time.",
             "Hi. You don't scare me, you know. I'm almost a grown-up."],
}))
EN.update(spread("talk.wolfwalkers.tot.hello", [
    "Hi! Who you? Who you are?",
    "Look, look! A stick! You want stick?",
]))
EN.update(single("talk.wolfwalkers.kid.day", {
    "curious": ["Good! I got up early to watch the sun rise. Why does it always rise on the same side?",
                "Good. I spent all morning counting ants: they walk in a line and never fight! How do they do it?",
                "Good, but it's getting late. Have you seen the sky turn orange? Who paints it?",
                "I should be asleep… But I hear strange noises and I want to know what they are. Do you?"],
    "shy": ["Fine… I was still half asleep. I'm embarrassed to yawn in front of you.",
            "Okay… I'm in the shade, watching. Watching is what I'm best at.",
            "Fine… I want to go home already. I feel calmer there.",
            "Bad… I don't like it when it gets dark. Will you walk me to the door? Just a little."],
    "playful": ["Great! I've already run two laps around the square and nobody has caught me yet.",
                "Super! We played hide and seek and nobody found me. Well… I think nobody looked. But I won!",
                "Great, but I'm so tired! Still, a little race to the well? You go first.",
                "Good! It's so exciting being out at night! … But Mum will scold me if she sees me."],
    "bold": ["Wonderful! Today I'm going to do something very brave. I don't know what yet, but it'll be huge.",
             "Great. I scared off a chicken all by myself. It almost pecked me, but I wasn't scared.",
             "It was a hero's day. I'm filthy up to my ears, which means it was a good one.",
             "I'm not afraid of the dark. Hardly. Well… can you check if there's something behind that bush?"],
}, [0, 1, 2, 3]))
EN.update(spread("talk.wolfwalkers.tot.day", [
    "Day! I ate… bread! Yum, yum!",
    "I played with dirt. So much dirt! Mum said: yuck!",
    "I sleepy… a little. Look, I yawn. Aaah.",
    "It's dark… I want mummy. You have mummy?",
]))
EN.update(by_voice("talk.wolfwalkers.kid.news", {
    "curious": ["Yes! I found a beetle with horns. I almost put it in a jar, but I let it go. Almost!",
                "They say a trader came through with a llama. A real llama! Have you ever seen one?",
                "The grown-ups whisper about the forest and stop when I come near. Do you know why?"],
    "shy": ["Um… the hen on the corner laid a huge egg. I saw it all by myself. Nobody else knows.",
            "Nothing… well, the smith sneezed so loud he scared the cat. I laughed inside.",
            "Today a cat let me pet it. It's the best news in the world… for me."],
    "playful": ["Yes! A sheep got loose and half the village ran after it! Best part of the day!",
                "There's new mud by the road! It's perfect for splashing. Don't tell my mum.",
                "I made up a new game: 'the floor is lava'! It's super dangerous! Want to play?"],
    "bold": ["Yesterday I saw a zombie far away… and I didn't run. Well, I walked very fast the other way.",
             "I'm going to be a guard when I grow up. I already train with a stick. It's really dangerous, stay back.",
             "I jumped the cow fence all by myself. No help. The cow didn't even notice."],
}))
EN.update(spread("talk.wolfwalkers.kid.news.golem", [
    "The iron giant let me touch his arm! It was cold and hard. I was a bit scared… and very excited!",
    "The iron giant never sleeps, did you know? That's why nobody on my street is scared at night. Well, almost nobody.",
]))
EN.update(spread("talk.wolfwalkers.kid.news.lonely", [
    "There used to be more kids to play with. Now I'm a bit bored. Want to be my friend?",
    "There aren't many people in the village. I hardly have anyone to play hide and seek with… Mum says more will come.",
]))
EN.update(spread("talk.wolfwalkers.tot.news", [
    "Chickie! I saw chickie. Peep, peep!",
    "Look! A butterfly! … It went. Bye, butterfly.",
]))
EN.update(by_voice("talk.wolfwalkers.kid.work", {
    "curious": ["Work? I don't work yet, I just ask questions. Mum says asking is more tiring than carrying buckets.",
                "I help the grown-ups and that's how I learn how everything's done. One day I'll have a really interesting trade!"],
    "shy": ["I… don't work yet. I only help sweep, and hardly anybody sees me.",
            "Mum says my job is growing up. It's hard. You have to eat your vegetables."],
    "playful": ["My job is playing! I'm the best in the village. I also have to sweep, but I do that… later.",
                "I had to carry a bucket today, but I dropped it and the water ran away. It was hilarious! Mum didn't think so."],
    "bold": ["I'm almost an apprentice. Today I carried a sack of wheat all by myself… well, half a sack.",
             "When I grow up I'll be the best at my trade. I haven't picked which one yet, but I'll be the best."],
}))
EN.update(spread("talk.wolfwalkers.tot.work", [
    "Wowk? Not me. I play. Play!",
    "Daddy works. I help. Look, my broom!",
]))
EN.update(single("talk.wolfwalkers.kid.weather", {
    "curious": ["You can see the whole sky today! What's behind the blue? And what are clouds made of?",
                "It's raining! Where does all that water come from? And where does it go after?",
                "What a noise! Is thunder a fight between clouds? Who wins?",
                "Have you seen snow? I think it's sleeping water. Does it wake up if you warm it?"],
    "shy": ["It's sunny… I like to sit in a sunny corner, nice and quiet.",
            "I like the rain from inside, listening to the roof. Outside I get wet and sad.",
            "I'm s-scared of thunder… Can I stay close to you for a bit?",
            "It's so cold… but snow is pretty, and so quiet…"],
    "playful": ["What a great sun for running! Right? Run with me!",
                "Rain, puddles! Jump, jump! … Mum says no. But just a little.",
                "Boom! Boom again! It's like a giant drum! … Okay, a little scary too.",
                "Snow! Snowballs! Your turn! … Sorry, I already threw it!"],
    "bold": ["A perfect day to explore beyond the fence. But don't tell Mum.",
             "Rain doesn't scare me. I can go out without a cloak. Although… I might sneeze a bit later.",
             "Thunder doesn't scare me! It's just noise. But cover your ears, just in case, okay?",
             "Snow isn't cold if you're brave. Look: I'm not shivering. … Can you tell I'm shivering?"],
}, KINDS))
for _kind, _text in zip(KINDS, ["Sun! Hi, sun!", "Water! Sky water! Splash, splash.", "Boom! Boom! Mummy!",
                                "White! Cold! Look, all white!"]):
    EN[f"talk.wolfwalkers.tot.weather.{_kind}"] = _text
_wolves_en = [
    ["My dad says wolfwalkers are bad. But I've never seen one. Have you?",
     "They say they turn into wolves and bite. Mum tells me to stay away… but why do they bite?"],
    ["The grown-ups say to be careful around them. I'm careful… from far away.",
     "Once I saw a big wolf between the trees and I ran. Mum says maybe it was… something else."],
    ["Hmm, I don't know. Some say they're bad and some say they're not. The grown-ups never agree.",
     "Wolfwalkers? They're like in stories, aren't they? But sometimes stories are true."],
    ["My mum says they're good. I want to see one. Will you introduce me?",
     "I heard they look after the forest. If they look after the forest, they must be like guardians."],
    ["I love them! When I grow up I want to be a wolfwalker. Awooo! Am I doing it right?",
     "Once I dreamed I ran with a pack. Waking up was the worst part of my day."],
]
for _i, _lines in enumerate(_wolves_en):
    EN.update(spread(f"talk.wolfwalkers.kid.wolves.{_i}", _lines))
EN.update(spread("talk.wolfwalkers.tot.wolves", [
    "Wolf? Scary! Mummy says… scary!",
    "Wolfie goes awooo. Right? Awooo!",
    "Wolfie! Pretty wolfie! I want hug!",
]))
for _voice, _text in zip(VOICES, [
        "Help me? I don't have errands yet, only questions. Ask a grown-up: they always need things.",
        "Um… I don't… errands are given by the grown-ups. Please ask them.",
        "Yes! Help me… play! For serious stuff, ask the grown-ups.",
        "I don't need help, I help everybody! But if you want real work, talk to an adult."]):
    EN[f"talk.wolfwalkers.kid.favor.{_voice}"] = _text
EN["talk.wolfwalkers.tot.favor"] = "Help? Mummy helps! You ask mummy."


# ================================================================================================ Book of the Moon
# Pages 24-30 (client/MoonBookScreen.java; art: generate_book_village.py). The right page fits about 16 lines of 19 letters.
ES.update({
    "book.wolfwalkers.moon.24": "§lHablar con aldeanos§r\n\nAgáchate y clic derecho a un aldeano de una aldea normal: se abre una charla. Pregúntale por su día, las novedades, su trabajo, el tiempo o los caminantes lobo. Charlar bien sube un poco su aprecio. El clic derecho normal sigue comerciando.",
    "book.wolfwalkers.moon.25": "§lOpiniones§r\n\nCada aldeano piensa distinto de los caminantes lobo, de hostil a devoto. Los hostiles no tratan con un lobo. Cerca de un predicador, una barra muestra qué opina la aldea: él empuja a sus vecinos hacia el odio, la compasión o la duda.",
    "book.wolfwalkers.moon.26": "§lLos niños§r\n\nLos niños contestan lo que preguntas, cada uno a su manera: curiosos, tímidos, juguetones o valientes. Los pequeños hablan con pocas palabras; los mayores repiten lo que oyen en casa. No dan encargos: te mandan con los mayores.",
    "book.wolfwalkers.moon.27": "§lFavores§r\n\nEn la charla pulsa «¿Puedo ayudarte?». Pueden pedirte objetos de su oficio, cazar monstruos cerca o llevar un recado a un vecino. Pulsa de nuevo para entregarlo. Tienes dos días y hasta 4 encargos.",
    "book.wolfwalkers.moon.28": "§lReputación§r\n\nCada aldea opina de ti, de Rechazado a Querido; lo ves en la charla. Los favores la suben. Golpear o matar aldeanos, o a su gólem, la baja, y como lobo deja mal a los tuyos. Si la descuidas, se enfría con los días.",
    "book.wolfwalkers.moon.29": "§lGanar confianza§r\n\nCada favor suma confianza con ese aldeano y, al llegar a un tope, piensa mejor de los lobos. Un hostil casi nunca pide ayuda, olvida rápido y exige constancia. Si te aprecian, la voz corre. Los predicadores no cambian.",
    "book.wolfwalkers.moon.30": "§lAsaltos§r\n\nDe vez en cuando, si estás con 3 o más caminantes lobo, llega un grupo de aldeanos furiosos. Los lobos se transforman y pelean. Derrótalos protegiendo a algún lobo y recibirás esmeraldas, un libro encantado, diamantes o hasta un lobo compañero.",
})
EN.update({
    "book.wolfwalkers.moon.24": "§lTalking to villagers§r\n\nSneak and right-click a villager of an ordinary village to start a chat. Ask about their day, the news, their work, the weather or the wolfwalkers. A good chat warms them up to you a little. A normal right-click still trades.",
    "book.wolfwalkers.moon.25": "§lOpinions§r\n\nEvery villager thinks differently of wolfwalkers, from hostile to devoted. Hostile ones will not deal with a wolf. Near a preacher, a bar shows what the village thinks: he pushes his neighbours towards hatred, compassion or doubt.",
    "book.wolfwalkers.moon.26": "§lThe children§r\n\nChildren answer exactly what you ask, each in their own way: curious, shy, playful or bold. The smallest use few words; the older ones repeat what they hear at home about wolves. They give no errands: they send you to the grown-ups.",
    "book.wolfwalkers.moon.27": "§lFavours§r\n\nIn a chat press \"Can I help?\". A villager may ask for items of their trade, for monsters hunted near the village, or for a message taken to a neighbour. Press the button again to hand it in. You have two days and up to 4 errands at once.",
    "book.wolfwalkers.moon.28": "§lStanding§r\n\nEach village has an opinion of you, from Outcast to Beloved, shown in the chat. Favours raise it. Hitting or killing villagers, or their golem, lowers it, and as a wolf shames your kind. It cools down if you neglect it.",
    "book.wolfwalkers.moon.29": "§lEarning trust§r\n\nEvery favour adds trust with that villager; at a threshold they think better of wolves. A hostile one rarely asks for help, forgets fast and wants steady effort. If you are esteemed, word spreads. Preachers never change.",
    "book.wolfwalkers.moon.30": "§lRaids§r\n\nNow and then, when you are with 3 or more wolfwalkers, a group of furious villagers arrives. The wolves transform and fight. Beat them while protecting a wolf and you will receive emeralds, an enchanted book, diamonds or even a companion wolf.",
})


# ================================================================================================ merge
def merge(path, extra, remove=()):
    with open(path, encoding="utf-8") as f:
        data = json.load(f)
    for key in remove:
        data.pop(key, None)
    data.update(extra)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)
        f.write("\n")


def main():
    merge(os.path.join(LANG, "es_es.json"), ES, OBSOLETE)
    merge(os.path.join(LANG, "en_us.json"), EN, OBSOLETE)
    for variant in ("es_cl", "es_ar", "es_mx", "es_uy", "es_ve", "es_ec"):
        shutil.copyfile(os.path.join(LANG, "es_es.json"), os.path.join(LANG, variant + ".json"))
    print(f"{len(ES)} Spanish and {len(EN)} English keys merged")


if __name__ == "__main__":
    main()
