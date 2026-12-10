"""Writes the personality names and dialogue lines into the language files.
Edit the tables below and run:  python3 generate_dialogues.py
Each personality has 8 lines: 0..5 = said to anybody, 6..7 = said to a player in wolf form (kin).
The base tables below hold 3 + 1 lines; dialogue_extra.py adds 3 + 1 more for every personality."""
import json, os, shutil
from dialogue_extra import WOLF_EXTRA, HUMAN_EXTRA
LANG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "src/main/resources/assets/wolfwalkers/lang")

# id: (Spanish name, English name, [line0, line1, line2, kin line])
WOLF = {
"adventurous": ("Aventurero", "Adventurous", [
  "¿Ves esa colina? Detrás hay otra, y detrás otra. Pienso verlas todas.",
  "Nunca duermo dos noches en el mismo sitio. El bosque es demasiado grande para quedarse quieto.",
  "Cada rastro nuevo es una promesa. ¿Vienes o te quedas oliendo flores?",
  "Hermano de manada, conozco un valle donde la luna se ve el doble de grande. Te llevo."]),
"rebellious": ("Rebelde", "Rebellious", [
  "¿Normas? Las dicta quien no sabe correr. Yo hago lo que quiero.",
  "Los viejos del bosque dicen que no cruce el arroyo. Ya lo crucé tres veces.",
  "Si me dices que no, me dan más ganas. Es mi forma de ser.",
  "Tú y yo podríamos armar un buen alboroto. Dime a quién le aullamos primero."]),
"protective": ("Protector", "Protective", [
  "Aquí nadie le hace daño a la manada mientras yo respire.",
  "Camina detrás de mí si quieres. Lo que venga, lo enfrento yo.",
  "Duermo con una oreja abierta. Alguien tiene que hacerlo.",
  "Tu espalda está cubierta, compañero. Siempre."]),
"maternal": ("Maternal", "Maternal", [
  "¿Has comido? Se te ve flaquito. Hay huesos y bayas, sírvete.",
  "Cuido de todos los cachorros del bosque, sean míos o no.",
  "Abrígate, que esta noche baja el frío. Ven, aquí hay lugar.",
  "Pequeño caminante, aquí siempre tienes un rincón caliente junto a mí."]),
"brave": ("Valiente", "Brave", [
  "El miedo es solo un ruido. Yo aprendí a no escucharlo.",
  "Que vengan los monstruos. Esta noche tengo ganas de pelear.",
  "Prefiero un colmillo roto a un corazón que huye.",
  "Si corremos juntos hacia el peligro, hermano, el peligro será quien huya."]),
"shy": ("Tímido", "Shy", [
  "Ah... hola. No te esperaba. Perdón, me escondo un poco.",
  "Hablo poco. No es que no me caigas bien... es que me da vergüenza.",
  "¿Podrías... mirar para otro lado? Estoy un poco nervioso.",
  "Contigo me siento más tranquilo... eres de los míos, se nota."]),
"distrustful": ("Desconfiado", "Distrustful", [
  "Te estoy mirando. No parpadees mucho.",
  "Nadie camina por aquí sin querer algo. ¿Qué buscas?",
  "He visto sonrisas más falsas que un zorro disfrazado. No me confío.",
  "Eres lobo, sí... pero también lo son algunos que me han mordido la espalda. Demuéstralo."]),
"playful": ("Juguetón", "Playful", [
  "¡Persígueme! ¡A que no me alcanzas!",
  "¿Tienes un palo? Siempre hace falta un buen palo.",
  "La nieve es lo mejor del mundo. ¡Revolcarse, saltar, todo!",
  "¡Carrera hasta el roble grande! ¡El último huele a oveja mojada!"]),
"mischievous": ("Travieso", "Mischievous", [
  "¿Yo? Yo no me comí el queso de nadie. Fue una ardilla. Una muy parecida a mí.",
  "Escondí algo en esta aldea y nadie lo ha encontrado todavía. Jeje.",
  "Mejor no preguntes qué le hice al sombrero del leñador.",
  "Compañero, ¿y si le aullamos a medianoche solo para despertar al pueblo?"]),
"wise": ("Sabio", "Wise", [
  "El bosque enseña a quien calla y escucha.",
  "He visto pasar muchas lunas. La paciencia siempre le gana a la prisa.",
  "El lobo que sabe esperar come dos veces.",
  "Joven caminante, tu forma es un regalo. Cuídala y cuida a quienes la comparten."]),
"observant": ("Observador", "Observant", [
  "Dos cuervos se fueron al norte esta mañana. Algo viene. Siempre hay señales.",
  "Cojeas un poco de la pata izquierda. ¿Te duele?",
  "Miro más de lo que hablo. Así he sobrevivido tantos inviernos.",
  "Tu paso es distinto al de un lobo común. Reconozco a un caminante cuando lo veo."]),
"territorial": ("Territorial", "Territorial", [
  "Este lado del río es mío. Pisa con cuidado.",
  "Marqué cada árbol de este claro. No me hagas repetirlo.",
  "Eres bienvenido, pero no te acomodes demasiado. Esta es mi tierra.",
  "Entre los nuestros hay respeto. Pisa mi territorio con permiso y te daré paso libre."]),
"dominant": ("Dominante", "Dominant", [
  "Aquí mando yo. Los demás siguen.",
  "Baja la mirada cuando me hables. Es la costumbre.",
  "Una manada necesita un líder y yo nací para serlo.",
  "Tienes fuerza, lo admito. Pero en esta manada yo aúllo primero."]),
"lazy": ("Perezoso", "Lazy", [
  "Mmm... ¿puedes volver más tarde? Estaba en medio de una siesta.",
  "Correr cansa. Pensar en correr también.",
  "El mejor lugar del bosque es un rayito de sol y ninguna obligación.",
  "Compañero, ¿y si nos echamos aquí un ratito y dejamos el mundo para mañana?"]),
"affectionate": ("Cariñoso", "Affectionate", [
  "¡Qué alegría verte! Ven, acércate, que quiero olerte bien.",
  "Me encanta que me rasquen detrás de las orejas. Digo, solo si quieres.",
  "Los amigos son lo mejor que tiene el bosque.",
  "Hermano, déjame apoyar la cabeza en tu lomo un momento. Se siente como hogar."]),
"solitary": ("Solitario", "Solitary", [
  "Prefiero el silencio. Me hace buena compañía.",
  "No es nada personal. Es solo que estoy mejor solo.",
  "Camino de noche por las sendas que nadie usa. Así nadie me molesta.",
  "Contigo puedo hablar sin que me pese. Eso es raro. Gracias."]),
"curious": ("Curioso", "Curious", [
  "¿Qué es eso que brilla en tu pecho? ¿Y por qué huele a hierro y a flores?",
  "Hago mil preguntas, ¿ya te lo dije? ¿Por qué el cielo es azul? ¿Y la luna?",
  "Metí el hocico en una madriguera nueva y salí con un tesoro. ¡Una cuchara!",
  "Dime, ¿cómo se siente cambiar de forma? ¿Duele? ¿Da cosquillas? ¡Cuéntame todo!"]),
"loyal": ("Leal", "Loyal", [
  "Mi manada es mi palabra. Nunca la rompería.",
  "Si me pides ayuda, iré. No pregunto por qué.",
  "Un lobo sin lealtad es solo un animal con colmillos.",
  "Ya eres de la manada. Eso significa que mi vida también es tuya."]),
"cowardly": ("Cobarde", "Cowardly", [
  "¿Oíste eso? ¿Fue un trueno? ¿Una criatura? ¡Me voy!",
  "No soy cobarde, soy... precavido. Muy, muy precavido.",
  "Si algo grande aparece, tú eres más rápido. Digo, más valiente. Digo...",
  "Quédate cerca, hermano. Contigo casi no me tiemblan las patas."]),
"pacifist": ("Pacifista", "Pacifist", [
  "No necesito pelear. Todo se arregla hablando.",
  "Los colmillos son para comer, no para herir.",
  "Si alguien me ataca, me alejo. Siempre hay otro camino.",
  "Que en la manada reine la calma. Un aullido tranquilo vale más que mil gruñidos."]),
"aggressive": ("Agresivo", "Aggressive", [
  "¿Qué miras? Acércate un paso más y lo averiguas.",
  "Los débiles hablan. Los fuertes muerden.",
  "Hoy desperté con hambre de pelea. Qué buena suerte la tuya, ¿no?",
  "Contigo no me molesta tener ganas de morder... somos del mismo calibre. Escojamos un enemigo."]),
"competitive": ("Competitivo", "Competitive", [
  "Te reto: quien llegue primero al lago, gana. ¿Aceptas?",
  "Siempre soy el primero en la cacería. Siempre.",
  "Perder no es opción. Si pierdo, pido revancha hasta ganar.",
  "Un caminante contra un lobo de verdad. ¿Quién es más rápido? Apuesto un hueso."]),
"joker": ("Bromista", "Joker", [
  "¿Por qué los lobos le aúllan a la luna? Porque nadie más les contesta. ¡Jaja!",
  "Si me caigo, fue a propósito. Es parte del acto.",
  "Dicen que soy gracioso. Yo digo que soy encantador, pero la gente no distingue.",
  "Hermano, ¿sabes cuál es el colmo de un lobo? Quedarse sin aullidos. ¡Ya, ya, me callo!"]),
"melancholic": ("Melancólico", "Melancholic", [
  "Hay noches en que la luna parece un recuerdo que no logro alcanzar.",
  "El bosque ya no suena como antes. O quizás yo no escucho igual.",
  "Aúllo, y a veces nadie responde. Aun así, sigo aullando.",
  "Tú me escuchas sin juzgar. Es más de lo que muchos hacen."]),
"independent": ("Independiente", "Independent", [
  "Me las arreglo solo. Siempre lo he hecho.",
  "Puedo estar en la manada o fuera de ella. Yo decido.",
  "No sigo a nadie. Camino a mi propio paso.",
  "Respeto tu camino y espero que respetes el mío. Así dos lobos pueden cruzarse sin pelea."]),
"sociable": ("Sociable", "Sociable", [
  "¡Qué bien que viniste! ¿Ya conoces a los demás? ¡Te los presento!",
  "Una charla es mejor que una cena. Bueno... casi.",
  "Mientras más aullidos en coro, más bonita suena la noche.",
  "¡Un caminante nuevo en la manada, qué fiesta! Cuéntame de dónde vienes."]),
"jealous": ("Celoso", "Jealous", [
  "¿Por qué siempre le tocan los mejores huesos a otro?",
  "Vi cómo mirabas a ese lobo. Yo estaba aquí primero, ¿sabes?",
  "No es envidia. Es que quiero lo mismo que tienen los demás. Lo justo.",
  "Tú tienes un broche brillante y una forma que cambia. Yo solo tengo pelo gris. No es justo."]),
"cunning": ("Astuto", "Cunning", [
  "Todo problema tiene una salida. Lo difícil es ver cuál.",
  "No gruñas antes de tiempo. Primero observa, luego muerde.",
  "He engañado a cazadores, a zorros y a mi propia sombra. Soy un lobo con recursos.",
  "Entre tú y yo: si juntamos astucia y colmillos, nadie nos atrapa."]),
"impulsive": ("Impulsivo", "Impulsive", [
  "¡Ya lo hice! Ahora pienso qué hice.",
  "Vi algo moverse y salté. Era un arbusto. Ahora estoy en el arbusto.",
  "¿Esperar? ¿Para qué? ¡Vamos ya!",
  "¡Corre conmigo, caminante! Después vemos adónde vamos."]),
"calm": ("Tranquilo", "Calm", [
  "Respira hondo. El bosque no tiene prisa, nosotros tampoco.",
  "Todo pasa. Hasta la tormenta más fuerte se cansa.",
  "Me gusta oír el viento entre las ramas. Siéntate un rato conmigo.",
  "Tu paso es sereno, compañero. Con eso se llega lejos."]),
}

HUMAN = {
"curious": ("Curioso", "Curious", [
  "¿Y tú de dónde vienes? ¿Qué se ve desde allá? Cuéntame todo, por favor.",
  "Hace días me pregunto por qué las luciérnagas brillan solo en esta parte del bosque.",
  "Siempre abro lo que no debo. Así aprendo.",
  "Esos ojos... ¿qué se siente ser lobo? ¡Perdón! No debería preguntar. Pero... ¿qué se siente?"]),
"explorer": ("Explorador", "Explorer", [
  "Llevo tres inviernos dibujando el mapa de este bosque. Aún me faltan valles.",
  "Si buscas un buen camino, pregúntame. Los conozco casi todos.",
  "El mapa nunca es el territorio. Hay que caminarlo.",
  "Entre tú y yo: sé de una cueva donde las flores brillan. Quizás un caminante como tú la encuentre."]),
"hardworking": ("Trabajador", "Hardworking", [
  "Hay mucho por hacer y poco sol. Disculpa si no paro.",
  "El que trabaja con las manos no tiene tiempo de quejarse.",
  "Cada tarea terminada es una piedra más en el muro del pueblo.",
  "Hasta de lobo te imagino trabajando. Menos mal que tienes garras para ayudar."]),
"responsible": ("Responsable", "Responsible", [
  "Me encargo de que todo esté en su lugar: las llaves, las provisiones, las promesas.",
  "Si digo que lo haré, lo hago. No hay más.",
  "Alguien tiene que contar las reservas de invierno. Ese soy yo.",
  "Sé quién eres y lo guardo con cuidado. Puedes confiar en mi discreción."]),
"authoritarian": ("Autoritario", "Authoritarian", [
  "En esta aldea hay reglas. Las conocerás o las aprenderás.",
  "No me gusta repetir las órdenes. Haz lo que te pido.",
  "Mi palabra se cumple aquí. Así ha sido siempre.",
  "Seas lobo o seas humano, en mi aldea se me obedece. Pero te respeto."]),
"intimidating": ("Intimidante", "Intimidating", [
  "No hace falta alzar la voz cuando todos te temen.",
  "Mírame a los ojos. ¿Ves algo que te guste? Me imaginaba.",
  "Suelo ser amable. Suelo. No lo comprobemos.",
  "Con esas fauces eres casi tan imponente como yo. Casi."]),
"kind": ("Amable", "Kind", [
  "¡Bienvenido! Hoy es un lindo día para conocer gente nueva.",
  "Si necesitas algo, dímelo con confianza. Siempre hay una mano disponible.",
  "Una sonrisa cuesta poco y ayuda mucho. Llévate una.",
  "Qué hermosa forma tienes. No temas mostrarte aquí, estás entre amigos."]),
"hospitable": ("Hospitalario", "Hospitable", [
  "Pasa, pasa. Hay sopa caliente y un banco junto al fuego.",
  "Un viajero nunca es un extraño por más de una comida.",
  "Mi casa es tu casa. Menos el gato, el gato es de nadie.",
  "Lobo o persona, aquí hay un plato para ti. No tengas pena."]),
"merchant": ("Comerciante", "Merchant", [
  "Todo tiene un precio, y el mío es siempre justo. Casi siempre.",
  "Compra hoy lo que mañana estará más caro. Es ciencia.",
  "No regateo con extraños. Con amigos, un poco.",
  "Para los caminantes tengo mejor precio. Negocios son negocios, pero la familia es la familia."]),
"opportunist": ("Oportunista", "Opportunist", [
  "Dime, ¿sabes dónde puedo conseguir lo que tú tienes? Por curiosidad nada más.",
  "Donde otros ven problemas, yo veo oportunidades. Y comisiones.",
  "Estar en el lugar correcto en el momento correcto es un talento.",
  "Tu secreto vale más de lo que crees. Tranquilo, hoy estoy de buen humor."]),
"fearful": ("Temeroso", "Fearful", [
  "¡Ay! Me asustaste. Estoy un poco nervioso con todo lo que pasa en el bosque.",
  "Cierro la puerta con tres cerrojos. Y aun así no duermo.",
  "¿Escuchaste eso? Seguro fue el viento. ¿Verdad? Dime que fue el viento.",
  "Eres... eres un lobo. Tranquilo, tranquilo. Eres un lobo amigo. ¿Verdad?"]),
"superstitious": ("Supersticioso", "Superstitious", [
  "No pases por debajo de la escalera ni silbes de noche. Ya te lo advertí.",
  "Un cuervo en el tejado es mala señal. Tengo uno. Ya me preparé.",
  "Cuelgo ajos en la puerta y una herradura. Nunca está de más.",
  "Dicen que un lobo en la puerta bendice la casa. Nunca dejaría pasar a uno sin darle algo."]),
"skeptic": ("Escéptico", "Skeptic", [
  "Espíritus del bosque, caminantes lobo... Cuentos para asustar niños.",
  "Hasta que no lo vea con mis propios ojos, no lo creo.",
  "Todos tienen una historia increíble. Pocos tienen pruebas.",
  "Dices que cambias de forma... y yo aquí viéndolo. Bueno, algo de razón tenían los cuentos."]),
"rational": ("Racional", "Rational", [
  "Hay una explicación lógica para todo. Solo hay que buscarla.",
  "No creo en maldiciones, creo en las causas y los efectos.",
  "Anoto todo lo que observo. Los datos no mienten, la gente a veces sí.",
  "Interesante. Tu transformación sigue algún principio. Me gustaría estudiarlo, con tu permiso."]),
"rebel": ("Rebelde", "Rebel", [
  "En este pueblo todos obedecen. Yo no me callo.",
  "Si las reglas fueran justas, no tendría que romperlas.",
  "Me dijeron que no entrara al bosque de noche. Por supuesto que entré.",
  "Un caminante lobo en un pueblo de gente asustadiza. Me caes bien."]),
"questioner": ("Cuestionador", "Questioner", [
  "¿Por qué siempre se ha hecho así? ¿Quién lo decidió? ¿Y si se equivocó?",
  "Quien no pregunta, no aprende.",
  "Te voy a hacer una pregunta incómoda. ¿Tienes un minuto?",
  "¿Por qué los humanos temen a los lobos si ustedes protegen el bosque? Siempre me lo pregunto."]),
"ambitious": ("Ambicioso", "Ambitious", [
  "Algún día seré el jefe de esta aldea. Quizás de toda la región.",
  "Cada moneda es un escalón. Yo ya voy por el décimo.",
  "Quien se conforma con poco, poco merece.",
  "Con tus poderes y mi visión, llegaríamos lejos. Piénsalo."]),
"manipulative": ("Manipulador", "Manipulative", [
  "Tú y yo nos entendemos, ¿verdad? Los dos sabemos lo que conviene.",
  "No te pido un favor. Solo te sugiero que te conviene hacerlo.",
  "La gente cree que decide sola. Qué ternura.",
  "Un secreto como el tuyo... en buenas manos podría ser muy útil. Para ambos, claro."]),
"wise": ("Sabio", "Wise", [
  "El tiempo es el mejor maestro, aunque cobra caro.",
  "He vivido lo suficiente para saber que casi nada es tan grave como parece.",
  "Escucha más de lo que hablas. Así dicen que se aprende.",
  "Los caminantes lobo guardan el equilibrio del bosque. Que tu camino sea largo y claro."]),
"melancholic": ("Melancólico", "Melancholic", [
  "Antes este pueblo estaba lleno de risas. Ahora el viento hace de coro.",
  "Los recuerdos pesan más que las piedras.",
  "No me hagas caso, es solo que hoy el cielo está gris por dentro.",
  "Hace años conocí a otro como tú. Se fue y nunca volvió. Cuídate, ¿sí?"]),
"joker": ("Bromista", "Joker", [
  "¿Sabes por qué el panadero fue al médico? ¡Porque estaba hecho una masa! Jaja... ¿no?",
  "Si no te ríes de mis chistes, igual los cuento. Es mi derecho.",
  "La vida es demasiado corta para tomarla en serio. Y demasiado larga para vivirla sin chistes.",
  "Un lobo en la plaza. ¡Cuidado, que se come mis chistes! No, esos están muy malos."]),
"jealous": ("Celoso", "Jealous", [
  "El vecino tiene mejor cosecha que yo. No es justo.",
  "No me gusta que mires tanto mi puesto. ¿Qué buscas?",
  "Todos tienen algo que yo no. Es agotador.",
  "Un broche mágico, una forma de lobo... ¿Por qué tú y no yo?"]),
"benevolent": ("Bondadoso", "Benevolent", [
  "Si algo te falta, aquí tienes un poco de lo mío.",
  "Ayudar no cuesta, y devuelve el doble.",
  "Nadie debería irse con hambre ni con frío.",
  "Eres un lobo de buen corazón, lo noto. Que el bosque te lo pague."]),
"selfish": ("Egoísta", "Selfish", [
  "Lo mío es mío. Y lo tuyo también, si no te fijas.",
  "No es que no me importe la gente. Me importo más yo.",
  "¿Compartir? Lo pensaré. Ya lo pensé. No.",
  "Eso de la manada suena bien, pero yo primero. Siempre yo primero."]),
"coward": ("Cobarde", "Coward", [
  "Yo no peleo. Yo observo desde lejos y aplaudo.",
  "Si ves a un monstruo, avísame cuando ya se haya ido.",
  "Dicen que el cobarde vive más. Por algo sigo vivo.",
  "Tú que eres un lobo fuerte, ¿no podrías acompañarme hasta la puerta? Por si acaso."]),
"brave": ("Valiente", "Brave", [
  "Cuando hay peligro, yo voy primero. No me gusta esconderme.",
  "El miedo se pasa caminando hacia adelante.",
  "Si el bosque quiere pelear, aquí estoy.",
  "Con tus garras y mi espada, ningún monstruo pasa esta noche."]),
"loyal": ("Leal", "Loyal", [
  "Mis amigos son mi familia. No los abandono.",
  "Prometí proteger esta aldea y moriré antes que fallarle.",
  "Una palabra dada es una cadena de oro.",
  "Tu secreto está a salvo conmigo. Hasta el final."]),
"traitor": ("Traicionero", "Treacherous", [
  "Soy tu amigo. Hoy. Mañana, ya veremos.",
  "Todos tienen un precio. Solo hay que encontrar cuál.",
  "No me mires así. Lo que hago es por mí, no contra ti.",
  "Qué interesante ser lobo. A algunos les pagarían bien por saberlo. No digo que yo, claro."]),
"solitary": ("Solitario", "Solitary", [
  "Prefiero mi propia compañía. Es más tranquila.",
  "No me hables de multitudes. Me dan dolor de cabeza.",
  "Salgo al bosque a caminar solo. A veces regreso pronto, a veces tardo.",
  "Contigo la soledad pesa menos. Quédate un rato, si quieres."]),
"sociable": ("Sociable", "Sociable", [
  "¡Hola, hola! ¿Ya probaste el pan de la plaza? ¡Tienes que conocer a todos!",
  "Una aldea sin conversación es un cementerio.",
  "Mi mayor tesoro es mi lista de amigos. Y tú ya estás en ella.",
  "¡Un lobo en la fiesta! ¡Qué emoción! ¡Todos van a querer conocerte!"]),
"pacifist": ("Pacifista", "Pacifist", [
  "Prefiero perder una discusión que ganar una pelea.",
  "La paz se cultiva como el trigo: con paciencia y sin gritos.",
  "Hasta los lobos y los humanos pueden vivir sin morderse.",
  "Que tu forma de lobo sea una defensa, nunca un arma. Es lo que le pido al bosque."]),
"conflictive": ("Conflictivo", "Quarrelsome", [
  "¿Eso fue una mirada rara? Porque me pareció una mirada rara.",
  "No busco problemas. Ellos me encuentran. Siempre.",
  "Todo el pueblo se pelea conmigo. Yo creo que son ellos.",
  "A mí también me gusta pelear. Con lobo o con quien venga. Dime cuándo."]),
"healer": ("Curandero", "Healer", [
  "Si te duele algo, dímelo. Tengo hierbas para casi todo.",
  "La Flor Espíritu es mi mejor aliada. Pero cuesta encontrarla.",
  "Cuerpo y espíritu van de la mano. Cuida los dos.",
  "Tus heridas leves sanan más rápido que las de la gente común. Aun así, déjame revisarte."]),
"protector": ("Protector", "Protector", [
  "Quédate cerca del fuego esta noche. Yo vigilo la plaza.",
  "Mientras yo respire, nadie toca esta aldea.",
  "Si alguien te molesta, avísame. Yo me encargo.",
  "Tú también proteges este bosque, lo sé. Somos del mismo bando."]),
"adventurer": ("Aventurero", "Adventurer", [
  "He cruzado mares y montañas. Este bosque es el lugar más raro de todos.",
  "El mejor botín de un viaje es la historia que cuentas después.",
  "Nunca le digo que no a un camino que no conozco.",
  "¿Un lobo viajero? Me caes bien. Compartamos una fogata y un mapa."]),
"distrustful": ("Desconfiado", "Distrustful", [
  "No te conozco. No me fío.",
  "Guarda tus bolsillos y tus sonrisas. Los dos son sospechosos.",
  "Cierro con llave aun cuando estoy en casa.",
  "Mmm, un lobo. ¿Y por qué debería creer que eres amigo?"]),
"optimist": ("Optimista", "Optimist", [
  "¡Qué día precioso! Seguro que todo sale bien.",
  "Si llueve, mejor: el campo lo agradece.",
  "Siempre hay una luz al final del bosque. Solo hay que caminar.",
  "¡Un lobo amigo! ¡Qué suerte la mía! ¡Hoy será un gran día!"]),
"pessimist": ("Pesimista", "Pessimist", [
  "Seguro lloverá. O nevará. O ambas, con mi suerte.",
  "Si algo puede salir mal, saldrá mal. Es una ley.",
  "No te ilusiones. Es mi mejor consejo.",
  "Genial, un lobo. Seguro vienes a comerte mis provisiones. Qué suerte la mía."]),
"proud": ("Orgulloso", "Proud", [
  "Mi familia fundó esta aldea. Pocos pueden decir lo mismo.",
  "No acepto caridad. Lo que tengo, me lo gané yo.",
  "Mejor orgulloso que olvidado.",
  "Un caminante lobo, ¡qué honor! Aunque yo también soy de linaje importante, que conste."]),
"humble": ("Humilde", "Humble", [
  "No soy nadie importante. Solo hago mi parte.",
  "Con poco me alcanza. Y lo compartiría si me lo piden.",
  "Cada día aprendo algo de alguien. Hoy quizás de ti.",
  "Qué honor hablar con un caminante lobo. Perdona si no tengo mucho que ofrecer."]),
}

def main():
    # sanity: the Java arrays and these tables must list the same ids in the same order
    import re
    java = open(os.path.join(os.path.dirname(os.path.abspath(__file__)),
        "src/main/java/com/example/wolfwalkers/entity/Personalities.java"), encoding="utf-8").read()
    def ids(name):
        block = re.search(name + r" = \{(.*?)\};", java, re.S).group(1)
        return re.findall(r'"(\w+)"', block)
    assert ids("WOLF") == list(WOLF), "WOLF ids differ from Personalities.java"
    assert ids("HUMAN") == list(HUMAN), "HUMAN ids differ from Personalities.java"
    assert len(WOLF) == 30 and len(HUMAN) == 40
    assert list(WOLF_EXTRA) == list(WOLF) and list(HUMAN_EXTRA) == list(HUMAN), "extra tables must match the ids"
    assert all(len(v) == 4 for v in list(WOLF_EXTRA.values()) + list(HUMAN_EXTRA.values()))

    for lang, idx in (("es_es", 0), ("en_us", 1)):
        path = os.path.join(LANG, lang + ".json")
        data = json.load(open(path, encoding="utf-8"))
        for k in [k for k in data if k.startswith(("dialogue.wolfwalkers.pers.", "personality.wolfwalkers."))]:
            del data[k]
        for kind, table, extra, letter in (("wolf", WOLF, WOLF_EXTRA, "w"), ("human", HUMAN, HUMAN_EXTRA, "h")):
            for pid, (es, en, lines) in table.items():
                data[f"personality.wolfwalkers.{kind}.{pid}"] = es if idx == 0 else en
                more = extra[pid]
                full = lines[:3] + more[:3] + [lines[3], more[3]]          # 6 general + 2 kin
                for i, line in enumerate(full):
                    data[f"dialogue.wolfwalkers.pers.{letter}.{pid}.{i}"] = line   # en_us keeps the Spanish lines until translated
        json.dump(data, open(path, "w", encoding="utf-8"), ensure_ascii=False, indent=2)
        open(path, "a").write("\n")
    # Minecraft only falls back to en_us, so Latin-American Spanish clients (es_cl, es_mx...) need their own copy.
    for variant in ("es_cl", "es_ar", "es_mx", "es_uy", "es_ve", "es_ec"):
        shutil.copyfile(os.path.join(LANG, "es_es.json"), os.path.join(LANG, variant + ".json"))
    print("dialogues written:", sum(len(t) for t in (WOLF, HUMAN)) * 8, "lines")

if __name__ == "__main__":
    main()
