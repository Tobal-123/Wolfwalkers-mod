#!/usr/bin/env python3
"""Añade las claves de cazadores y de incursiones por oleadas a todos los lang (idempotente, formato de una línea).
Uso: python tools/add_hunter_lang.py src/main/resources/assets/wolfwalkers/lang"""
import json, sys, pathlib

K = {
 "entity.wolfwalkers.wolf_hunter": ("Wolf Hunter", "Cazador de lobos"),
 "item.wolfwalkers.wolf_hunter_spawn_egg": ("Wolf Hunter Spawn Egg", "Huevo de cazador de lobos"),
 "hunter.wolfwalkers.role.scout": ("Scout Hunter", "Cazador explorador"),
 "hunter.wolfwalkers.role.tracker": ("Tracker", "Rastreador"),
 "hunter.wolfwalkers.role.leader": ("Hunt Leader", "Líder de cacería"),
 "hunter.wolfwalkers.rep.up": ("The neighbours are glad the hunters are gone.", "Los vecinos se alegran de que los cazadores ya no estén."),
 "hunter.wolfwalkers.rep.down": ("The neighbours resent what you did to their hunters.", "Los vecinos te guardan rencor por lo que hiciste a sus cazadores."),
 "hunter.wolfwalkers.warn.0": ("Hunters are in the woods! Hide, wolf friend!", "¡Hay cazadores en el bosque! ¡Escóndete, amigo lobo!"),
 "hunter.wolfwalkers.warn.1": ("Quick, they are coming for you! Not everyone here wants you hurt.", "¡Rápido, vienen a por ti! No todos aquí quieren que te hagan daño."),
 "hunter.wolfwalkers.warn.2": ("Run to the trees. I did not see you.", "Corre hacia los árboles. Yo no te he visto."),
 "hunter.wolfwalkers.shout.0": ("There! A wolf! Over here, hunters!", "¡Ahí! ¡Un lobo! ¡Por aquí, cazadores!"),
 "hunter.wolfwalkers.shout.1": ("Do not let that beast get away!", "¡Que no se escape esa bestia!"),
 "hunter.wolfwalkers.shout.2": ("Finally someone will deal with it. Get it!", "Por fin alguien se ocupa de ella. ¡A por ella!"),
 "entity.wolfwalkers.raider.brute": ("Furious Brute", "Bruto enfurecido"),
 "entity.wolfwalkers.raider.archer": ("Furious Archer", "Arquero enfurecido"),
 "entity.wolfwalkers.raider.captain": ("Raid Captain", "Capitán de la incursión"),
 "quest.wolfwalkers.raid.wave": ("Wave %1$s of %2$s", "Oleada %1$s de %2$s"),
 "quest.wolfwalkers.raid.wave.final": ("Final wave!", "¡Última oleada!"),
 "quest.wolfwalkers.raid.bar.wave": ("Village under attack · wave %1$s/%2$s · attackers: %3$s", "Aldea bajo ataque · oleada %1$s/%2$s · atacantes: %3$s"),
 "quest.wolfwalkers.raid.captain.fall": ("The captain has fallen! The attackers falter.", "¡El capitán ha caído! Los atacantes flaquean."),
 "book.wolfwalkers.moon.39": ("§lHunters§r\n\nVillagers who comb the forest for wolves, in small parties: scouts, trackers and a rare leader. They pick up signs, follow trails and, with enough clues, find where a pack rests. Big packs are easier to find. Sneaking, Peace Soup and friendly villagers help you hide. Iron hurts you more.",
   "§lCazadores§r\n\nAldeanos que peinan el bosque en busca de lobos, en pequeñas partidas: exploradores, rastreadores y, rara vez, un líder. Recogen rastros, siguen huellas y, con suficientes indicios, descubren dónde descansa una manada. Las manadas grandes se encuentran antes. Agacharte, la Sopa de la Paz y los aldeanos amigos te ayudan a esconderte. El hierro te hiere más."),
 "book.wolfwalkers.moon.40": ("§lRaid waves§r\n\nRaids now come in waves: grunts first, then brutes and archers, and a captain in the last one. Beat the captain and the rest falter. Attackers appear well away from you. More waves, a better reward.",
   "§lOleadas§r\n\nLas incursiones llegan por oleadas: primero soldados, luego brutos y arqueros y, en la última, un capitán. Derrota al capitán y los demás flaquean. Los atacantes aparecen lejos de ti. Más oleadas, mejor recompensa."),
 "book.wolfwalkers.diary.1": ("The hunters came with the first snow. We hid below, but they read the smoke of our hearths. If you find this, take what is left, and keep your pack away from the trees.",
   "Los cazadores llegaron con la primera nieve. Nos escondimos abajo, pero leyeron el humo de nuestros hogares. Si encuentras esto, llévate lo que quede y mantén a tu manada lejos de los árboles."),
 "book.wolfwalkers.diary.2": ("Day 6. Tracks again by the stream. Three wolves, maybe four. The tracker says the den is close: the more of them there are, the easier they are to read. Tomorrow we find it.",
   "Día 6. Otra vez huellas junto al arroyo. Tres lobos, quizá cuatro. El rastreador dice que la guarida está cerca: cuantos más son, más fácil es leerlos. Mañana la encontramos."),
 "book.wolfwalkers.diary.3": ("Not everyone wanted this. Some of us left food at the forest's edge for the wolves. The ones who feared them won the argument. Do not settle where the signs can be read.",
   "No todos querían esto. Algunos dejábamos comida en el linde del bosque para los lobos. Los que les temían ganaron la discusión. No te asientes donde los rastros se puedan leer."),
}
d = pathlib.Path(sys.argv[1])
for f in sorted(d.glob("*.json")):
    data = json.loads(f.read_text(encoding="utf-8"))
    added = 0
    for k, (en, es) in K.items():
        if k not in data:
            data[k] = en if f.stem.startswith("en_") else es
            added += 1
    f.write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    print(f"{f.name}: +{added}")
