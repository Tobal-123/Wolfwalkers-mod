"""Lines for needs, welcome home and village welcomes. Six voices (see WolfVoice.java), 2 variants each.
Run generate_pack_dialogues.py after editing. As in the rest of the mod, the dialogue stays in Spanish in every language file."""
VOICES = ["proud", "warm", "lazy", "wild", "joker", "quiet"]
NEEDS = {
"hurt": {
 "proud": ["*Aprieta los dientes.* Estoy herido, pero no lo digas muy alto. Ayúdame a llegar a un sitio seguro.", "Que no me vean flaquear. Necesito curarme... ahora."],
 "warm": ["Me duele mucho... ¿te quedas conmigo mientras me curo?", "Cuídame, por favor. Con tu compañía me repongo antes."],
 "lazy": ["Ay... duele. Y encima moverse cuesta. ¿Me traes un ungüento?", "Estoy mal herido. Si alguien pudiera curarme sin que me levante..."],
 "wild": ["Me hirieron y no pude ni correr. ¡Necesito un ungüento ya!", "Esto no estaba en mi ruta... estoy herido, ayuda."],
 "joker": ["Ja... auch. Si sigo así, el chiste soy yo. ¿Me curas?", "Estoy herido, pero mi sentido del humor sigue sano. ¡Ayuda, anda!"],
 "quiet": ["...estoy herido. Por favor, no me dejes solo.", "Me duele... necesito curarme. En silencio, si puede ser."]},
"thirsty": {
 "proud": ["Tengo la garganta seca. Un lobo fuerte también necesita agua: llévame a ella.", "Sed. Ni lo discutas: agua, ya."],
 "warm": ["Tengo sed, compañero... ¿bebemos juntos?", "¿Me acompañas a buscar agua? Con compañía sabe mejor."],
 "lazy": ["Sed... pero el agua está lejos. ¿Y si el agua viniera a mí?", "Tengo sed, y moverme cuesta. Aun así, agua, por favor."],
 "wild": ["¡Tengo sed! Conozco muchos arroyos, pero ninguno cerca. ¡Vamos a buscar uno!", "Mi lengua es lija. Agua, ¡y rápido!"],
 "joker": ["Estoy más seco que un hueso... y eso que me encantan los huesos. ¡Agua!", "Si no bebo pronto, me convierto en polvo. ¡Un charquito, por favor!"],
 "quiet": ["Tengo sed... aunque no quería molestar.", "Agua. Un poco, si no es mucho pedir."]},
"hungry": {
 "proud": ["Un lobo hambriento es un lobo peligroso. Tráeme carne.", "Mi estómago ruge más que yo. Quiero comer."],
 "warm": ["Tengo hambre... ¿compartimos algo? Siempre sabe mejor entre dos.", "Mi panza protesta. ¿Tienes un poco de carne para mí?"],
 "lazy": ["Hambre... pero ir a cazar da mucha pereza. ¿Me traes algo?", "Si cae un trozo de carne a mi lado, no pienso ni levantarme."],
 "wild": ["¡Tengo hambre! ¿Cazamos algo o buscamos bayas? ¡Vamos!", "Mi nariz huele comida a lo lejos... pero no la alcanzo. ¡Corramos!"],
 "joker": ["Mi estómago hace música. ¿Le das de comer al artista?", "Tengo tanta hambre que hasta tu sombra se ve apetitosa. ¡Es broma! ...casi."],
 "quiet": ["Tengo hambre... perdón por decirlo.", "Algo de carne, si hay de sobra."]},
"tired": {
 "proud": ["No estoy cansado... solo descanso estratégicamente. Déjame un rato.", "Hasta el más fuerte necesita dormir. Un momento y vuelvo a estar listo."],
 "warm": ["Estoy muy cansado, compañero. ¿Descansamos juntos un ratito?", "Me caigo de sueño... quédate cerca mientras duermo, ¿sí?"],
 "lazy": ["Por fin alguien nota que necesito una siesta. Gracias.", "Cansado. Como siempre. Pero esta vez de verdad."],
 "wild": ["He corrido tanto que ya no siento las patas. Necesito parar.", "Mañana corro el doble... hoy, descanso."],
 "joker": ["Estoy tan cansado que me duermo mientras hablo... zzz... ¿qué decía?", "Mis patas piden vacaciones. Les dije que sí."],
 "quiet": ["Estoy agotado... un rincón tranquilo y ya.", "Necesito dormir. Solo un poco, en silencio."]},
"lonely": {
 "proud": ["Un lobo puede estar solo, pero no para siempre. Acércate.", "La manada se ha quedado quieta sin ti. Ven."],
 "warm": ["Te echo de menos... Quédate un rato conmigo, ¿sí?", "Me siento solito. Un poco de compañía me haría bien."],
 "lazy": ["Me siento solo... pero no tengo ganas de buscar a nadie. ¿Vienes tú?", "¿Te echas aquí a mi lado? No hace falta hablar."],
 "wild": ["Mucho bosque y poca compañía. ¿Salimos juntos a explorar?", "Corrí hasta aquí y no había nadie. Acompáñame."],
 "joker": ["Sin ti no tengo a quién gastarle bromas. ¡Ven!", "Estoy tan solo que hablo con mi sombra, y es muy mala conversadora."],
 "quiet": ["Estoy solo... no sabía si decírtelo.", "Cuando estás cerca, el bosque se siente más pequeño. Quédate."]},
}
GREET = {   # the owner comes home
 "proud": ["¡Has vuelto! La manada estaba en orden, como debe ser.", "Bienvenido. Todo bajo control, como siempre."],
 "warm": ["¡Qué alegría verte! ¡Te estábamos esperando!", "¡Bienvenido a casa! Te echamos de menos."],
 "lazy": ["Ah, llegaste... qué bien. Saludo desde aquí, sin levantarme.", "Hola... mmm... bienvenido. Me acerco en cuanto termine de bostezar."],
 "wild": ["¡Por fin! ¡Tengo tantos rastros nuevos que contarte!", "¡Volviste! ¿Salimos a correr ya?"],
 "joker": ["¡Miren quién llegó! ¡El invitado de honor... y el que trae la carne!", "Ja, ja, ¡bienvenido! Hasta los huesos se alegraron."],
 "quiet": ["...Hola. Me alegra que hayas vuelto.", "Qué bien que estás aquí. Se te echaba de menos."]}
VILLAGE_WOLF = {   # a villager in wolf form welcomes a human
 "proud": ["*Te mira de arriba abajo.* Eres bienvenido en nuestra aldea. Compórtate.", "Un humano en la aldea... bien, mientras respetes el bosque."],
 "warm": ["*Mueve la cola.* ¡Bienvenido! Siéntete como en casa.", "¡Una visita! Pasa, pasa, hay sitio para todos."],
 "lazy": ["*Bosteza.* Bienvenido... si necesitas algo, avísame, desde aquí.", "Hola, visitante. La aldea es tranquila: no hagas ruido."],
 "wild": ["*Salta a tu alrededor.* ¡Visitas! ¿Vienes de lejos? ¡Cuéntame!", "¡Bienvenido! Esta noche el bosque está precioso, ¡ven!"],
 "joker": ["*Ladea la cabeza.* ¡Un humano! ¿Traes galletas?", "¡Bienvenido! Ten cuidado: aquí hasta los lobos tienen sentido del humor."],
 "quiet": ["*Te observa con calma.* ...Bienvenido.", "Eres bienvenido. Camina despacio, y todo irá bien."]}
VILLAGE_HUMAN = {
 "proud": ["Bienvenido a nuestra aldea, viajero. Aquí se respeta al bosque.", "Un forastero... pasa, pero no olvides quién vive aquí."],
 "warm": ["¡Bienvenido! Pasa, siéntate, hay pan recién hecho.", "¡Qué alegría una visita! Aquí siempre hay un sitio para ti."],
 "lazy": ["Ah, hola... bienvenido. Si necesitas algo, pregúntale a otro.", "Bienvenido... Disculpa, estaba descansando un rato."],
 "wild": ["¡Un viajero! ¿Qué caminos has recorrido? ¡Cuéntame!", "¡Bienvenido! Dime, ¿viste algo curioso por el camino?"],
 "joker": ["¡Vaya, un visitante! Rápido, escondan los pasteles... ¡es broma!", "¡Bienvenido! Aquí nadie muerde. De día."],
 "quiet": ["Bienvenido. Aquí estás a salvo.", "Hola... Pasa con calma. Aquí nadie te hará daño."]}
def all_lines():
    out = {}
    for kind, voices in NEEDS.items():
        for v, ls in voices.items():
            for i, t in enumerate(ls): out["dialogue.wolfwalkers.need.%s.%s.%d" % (kind, v, i)] = t
    for name, table in (("greet", GREET), ("village.wolf", VILLAGE_WOLF), ("village.human", VILLAGE_HUMAN)):
        for v, ls in table.items():
            for i, t in enumerate(ls): out["dialogue.wolfwalkers.%s.%s.%d" % (name, v, i)] = t
    return out
