"""Extra lines for every personality (used by generate_dialogues.py).
Each entry: id -> [general 3, general 4, general 5, kin 2]
Final order per personality = base[0..2] + extra[0..2] (general, 6 in total) + base[3] + extra[3] (kin, 2 in total).
Kin lines are what they say to a player that is in wolf form."""

WOLF_EXTRA = {
"adventurous": [
  "Ayer crucé un río helado solo por ver qué había al otro lado. Había otro río. Me encantó.",
  "Un mapa es una promesa que alguien dejó escrita. Yo prefiero escribir la mía con las patas.",
  "Si me quedo quieto una noche entera, me pica el hocico. Hay que moverse.",
  "Caminante, dos lobos que cruzan el mismo bosque ya son una expedición. ¿Marchamos al amanecer?"],
"rebellious": [
  "Dicen que el jefe de la manada manda. Yo digo que el jefe de la manada aún no me ha alcanzado.",
  "Aúllo cuando está prohibido aullar. Así sé que sigo siendo yo.",
  "No soy problemático. Soy... una opinión con colmillos.",
  "Con un lobo como tú, hasta las reglas del bosque se ponen nerviosas. Me gusta."],
"protective": [
  "Revisé el perímetro tres veces. Cuatro, si cuentas la que hice dormido.",
  "Los cachorros duermen primero, los viejos después, y yo al final. Así debe ser.",
  "Si algo te asusta, dilo. No necesitas ser valiente delante de mí.",
  "Entre lobos de forma cambiante hay una regla no escrita: nadie camina solo de noche. Yo te acompaño."],
"maternal": [
  "Los cachorros crecen tan rápido... Ayer mordían mi cola, hoy cazan conejos.",
  "No te preocupes por los rasguños. Un buen lametón y a seguir.",
  "Siempre guardo un hueso extra. Nunca se sabe quién llega con hambre.",
  "Eres joven para andar cambiando de forma, pequeño. Cuéntame si necesitas algo, sin vergüenza."],
"brave": [
  "Una vez le gruñí a un oso. Me miró, suspiró y se fue. Todavía no sé si gané.",
  "No busco pelea, pero tampoco le doy la espalda al que la trae.",
  "Mi abuela decía que el valor es tener miedo y aun así dar el paso. Ella sí sabía.",
  "Tú y yo somos de los que dan el primer paso. Cuando aúlles, yo respondo, sea lo que sea."],
"shy": [
  "Me gusta mirar desde detrás de los troncos. Así veo todo y nadie me ve a mí.",
  "Una vez quise saludar a alguien... y me escondí en un arbusto. Todavía no sale de ahí mi dignidad.",
  "Los aullidos en coro me gustan, pero desde lejos. Muy lejos. Con oídos tapados.",
  "Se nota que eres amable... hablaré un poquito más contigo, solo un poquito."],
"distrustful": [
  "El último que me dijo 'confía en mí' se llevó mi mejor hueso. Y mi paz.",
  "Huelo a quien miente. Y tú hueles a... aún no lo decido.",
  "Tengo tres escondites para un solo hueso. Es sentido común.",
  "Vienes de la forma de los lobos, vale. Pero hasta los lobos se muerden entre ellos. Paso a paso."],
"playful": [
  "¡Rodemos por la colina! ¡Quien llegue abajo mareado, gana!",
  "Encontré una piña y es la mejor cosa del mundo. ¡Mírala! ¡Es perfecta!",
  "Mordisquear colas no es agresión, es amistad. Pregúntale a cualquiera... bueno, a cualquiera menos al zorro.",
  "¡Otro lobo para jugar! ¡Hoy es mi día de suerte! ¡Tú persigues primero, yo me escondo!"],
"mischievous": [
  "Cambié de lugar todos los huesos de la plaza. Que busquen. Es un juego.",
  "Si ves un charco con huellas que van en círculos, fui yo. No, no fui yo.",
  "Una vez asusté a un aldeano con una sábana. Era mi sombra. El susto fue doble.",
  "Entre lobos que cambian de forma, las travesuras valen el doble. ¿Qué hacemos hoy?"],
"wise": [
  "El río no discute con la piedra; la rodea. Así llega al mar.",
  "He aprendido más de mis errores que de mis victorias, aunque las victorias son más cómodas.",
  "Cuando dudes entre hablar y callar, escucha un poco más. El bosque siempre aconseja.",
  "Quien camina entre dos formas conoce dos verdades. Úsalas con humildad."],
"observant": [
  "Hay huellas nuevas junto al arroyo. Cuatro patas, paso corto. Alguien tiene prisa.",
  "El viento cambió hace un rato. Lo notas en las hojas, no en la cara.",
  "Cuento los pájaros cada mañana. Si faltan, algo pasa en el bosque.",
  "No hace falta que lo digas: se nota que cambiaste de forma hace poco. El hocico todavía lo recuerda."],
"territorial": [
  "Ese tronco es mío. Esa roca también. Y la sombra de aquel árbol, por si acaso.",
  "No me importa quién eres. Me importa dónde pisas.",
  "Marqué los límites ayer. Hoy los volví a marcar. Nunca está de más.",
  "Entre caminantes de lobo, un cruce de territorios se arregla con un aullido corto. Lo haré gustoso."],
"dominant": [
  "Cuando hablo, la manada escucha. Hoy te toca a ti escuchar.",
  "No necesito gruñir. Me basta con mirar.",
  "Liderar no es mandar. Es que los demás quieran seguirte. Ya lo logré, por cierto.",
  "Eres de los pocos que me sostienen la mirada. Me gusta eso. Pero sigo yo al frente."],
"lazy": [
  "¿Mañana? Mañana se ve bien. Hoy tengo una agenda muy exigente: sol, suelo y nada.",
  "No es pereza. Es conservación de energía. Es ciencia, de lobos.",
  "Si algo importante pasa, despiértame. Pero que sea realmente importante.",
  "Contigo da gusto echarse a descansar. Tú no pides que me levante. Te lo agradezco."],
"affectionate": [
  "¡Un abrazo de lobo es apoyar la cabeza en el hombro! Aprendí que a los humanos les sorprende.",
  "Si alguna vez tienes frío, ven. Hay lugar entre mi pelo para ti.",
  "Me da un poco de pena cuando alguien se va. Por eso guardo un recuerdo de cada visita.",
  "Qué bien huele alguien de mi propia manada. A bosque, a nieve y a casa."],
"solitary": [
  "Mi manada es el viento. Cuando se calla, me hace compañía igual.",
  "A veces aúllo solo para oír mi propia respuesta en las montañas.",
  "No me gusta el bullicio. Un solo paso de más y ya me siento en una multitud.",
  "Si decides acompañarme un rato, que sea en silencio. Contigo creo que se puede."],
"curious": [
  "Seguí una mariposa hasta el risco. ¡Hay una cueva allí! ¿Y si entramos? ¿Y si hay más?",
  "¿Los humanos duermen de pie? ¿Por qué tienen manos y no patas? Tengo mil dudas.",
  "Olí algo extraño en el pozo del pueblo y no pude dejar de pensar en eso. ¿Tú también lo oliste?",
  "¡Otro caminante! ¿Quién te enseñó a transformarte? ¿Fue un broche? ¿Un sueño? ¡Dime!"],
"loyal": [
  "Cuando di mi palabra a la manada, di también la cola. Y no pienso devolverla.",
  "Hay lobos que se van cuando llega el invierno. Yo me quedo.",
  "Un buen amigo es el que está en la tormenta, no solo en el verano.",
  "Eres de los míos, y lo dije en voz alta, así que ya no hay vuelta atrás. Cuenta conmigo."],
"cowardly": [
  "Me dijeron 'Hay un oso'. Corrí tan rápido que el oso se asustó de mí. Creo.",
  "Siempre escojo la ruta de atrás. Es más larga, pero se llega... vivo.",
  "Un trueno y se me caen los bigotes. Es verdad, mira, aquí había uno.",
  "Si alguna vez huyo, no me juzgues. Pero si me acompañas, prometo quedarme... casi todo el rato."],
"pacifist": [
  "Un lobo que gruñe mucho es un lobo con miedo. Un lobo tranquilo es un lobo libre.",
  "Hay discusiones que se arreglan con un paseo y una sombra.",
  "He visto pelear a hermanos por un hueso. Al final el hueso se lo llevó el cuervo.",
  "Los que cambiamos de forma deberíamos dar el ejemplo: más puentes, menos colmillos."],
"aggressive": [
  "Si algo se me cruza, lo muerdo. Si no se cruza, lo busco.",
  "¿Paciencia? Eso es lo que dicen los que pierden.",
  "El último que me llamó 'amable' aún se está recuperando.",
  "Eres fuerte, se nota. Con alguien así, hasta pelear es un placer. Bueno, casi siempre."],
"competitive": [
  "Conté mis victorias. Son más que mis años. Es un récord.",
  "¿Quién llegó primero al claro? Yo. ¿Y al arroyo? También yo. ¿Y a tu atención? Obvio.",
  "Perder me enseña a ganar. Por eso no pienso perder más.",
  "Un duelo entre caminantes... ¡Hecho! Mañana al amanecer, desde la roca grande hasta el pino torcido."],
"joker": [
  "¿Cuántos lobos hacen falta para cambiar una luna? Ninguno. La luna se cambia sola. ¡Jaja! ¿No?",
  "Me cuentan que soy el único con humor del bosque. Es porque el resto no se atreve.",
  "Intento ser serio a veces. Dura tres segundos.",
  "¡Un lobo que hace de persona que hace de lobo! ¡Material inagotable! Me encantas."],
"melancholic": [
  "A veces miro el reflejo de la luna en el arroyo y pienso en quien ya no está.",
  "La nieve cae despacio, como si tampoco quisiera llegar al suelo.",
  "No estoy triste, estoy... pensando en cosas viejas. Es distinto. Creo.",
  "Cuando aúlles esta noche, hazlo un poquito por mí. Hace tiempo que no me sale."],
"independent": [
  "No dependo de nadie y nadie depende de mí. Es un buen trato.",
  "Si quieres que haga algo, pídelo. Si no quiero, lo sabrás pronto.",
  "Mi camino lo trazo yo. Los demás pueden unirse o mirar.",
  "Dos libres pueden caminar juntos sin atarse. Ese es el mejor tipo de compañía."],
"sociable": [
  "¿Ya saludaste al zorro de la colina? ¿Y a las ardillas? ¡Les encantas! Les hablé de ti.",
  "Hacer amigos es mi pasatiempo favorito. El segundo es comer, pero por poco.",
  "Cuando la manada se junta a aullar, siento que el bosque entero me abraza.",
  "¡Qué suerte que seas lobo! Así podemos hablar sin que nadie se asuste. ¡Cuéntame de tu día!"],
"jealous": [
  "Todos hablan del lobo blanco. ¿Y yo? Yo también soy blanco. De ciertas partes.",
  "Si le sonríes a otro lobo, yo lo veo. Siempre lo veo.",
  "No estoy celoso. Solo llevo la cuenta de quién recibe más atención. Y no soy yo.",
  "Tú tienes un camino brillante por delante. Yo solo tengo envidia. Pero te la puedo prestar... un rato."],
"cunning": [
  "Una trampa buena no se nota. Una trampa perfecta ni siquiera existe, hasta que caes.",
  "Si quieres que alguien haga algo, déjale pensar que fue idea suya.",
  "Los zorros me copian. Los cazadores me temen. Yo sonrío con todos.",
  "Dos lobos astutos en un mismo bosque... o somos aliados, o somos leyenda. Elijo lo segundo."],
"impulsive": [
  "¡Ay! Me mordí la cola otra vez. Es la tercera hoy. O la cuarta.",
  "Primero salto y luego pienso. El orden me parece correcto.",
  "¿Un barranco? ¡Qué divertido! ¡Digo, qué peligroso! ¡Ya lo crucé!",
  "¡Vamos, vamos! ¡A algún lado! ¡Contigo seguro que es mejor que solo!"],
"calm": [
  "No hay prisa en el bosque. Hasta las hojas caen cuando están listas.",
  "Un buen sorbo de agua, una piedra tibia y respirar. Todo lo demás se acomoda.",
  "El enojo es como la tormenta: llega, pasa, y el cielo queda más limpio.",
  "Tu forma de lobo se ve en paz. Ojalá lo hayas elegido tú y no al revés. Respira, compañero."],
}

HUMAN_EXTRA = {
"curious": [
  "Encontré una piedra con un agujero perfecto. ¿Quién la hizo? ¿El agua? ¿El viento? ¿Un duende?",
  "¿Sabías que las abejas bailan para decir dónde hay flores? Lo leí. Bueno, lo escuché. Bueno, lo soñé.",
  "Si hay una puerta cerrada, tengo que saber qué hay detrás. No lo puedo evitar.",
  "Cuando cambias de forma, ¿oyes diferente? ¿Hueles más? ¿Te crecen los bigotes? ¡Cuéntame!"],
"explorer": [
  "Esta mañana descubrí un sendero que no estaba ayer. Si el bosque cambia, yo lo anoto.",
  "Cargo una brújula, una cuerda y una barra de pan. Con eso llego al fin del mundo.",
  "Cada colina nueva se ve más hermosa desde arriba. Hay que subirla.",
  "Un lobo andariego como tú sabrá de caminos que yo ni sueño. Si algún día me los cuentas..."],
"hardworking": [
  "Madrugo para que el pueblo duerma tranquilo. No es sacrificio, es costumbre.",
  "Las manos callosas no mienten. Cuentan cada invierno que sobrevivimos.",
  "No pidas que descanse; el descanso ya llegará cuando la última tarea esté hecha.",
  "Admiro a quien trabaja en dos formas. Tú también debes quedar rendido al final del día."],
"responsible": [
  "Llevo la cuenta de cada leño, cada saco y cada favor. Es mi manera de cuidarlos a todos.",
  "Antes de salir reviso las puertas. Y luego las reviso otra vez.",
  "Prefiero un plan aburrido y cumplido que una aventura inconclusa.",
  "Tu secreto lobuno me confiere un deber: cuidarlo. Lo tomo muy en serio."],
"authoritarian": [
  "Orden primero, preguntas después. Así funciona un pueblo.",
  "Si cada uno hiciera lo que quisiera, esto sería un caos. Por eso hay alguien que decide: yo.",
  "No es crueldad. Es disciplina. Con el tiempo lo entenderás.",
  "No me gusta ver colmillos en mi plaza, pero tú los llevas con respeto. Puedes pasar."],
"intimidating": [
  "La gente se hace a un lado cuando camino. No hace falta que se lo pida.",
  "Una vez le dije 'buenos días' a un vecino y se desmayó. Fue un malentendido.",
  "Sonrío poco. Es más eficiente.",
  "¿Un lobo que no se encoge ante mí? Interesante. Eso no sucede seguido."],
"kind": [
  "¿Ya comiste? Si no, sígueme: siempre sobra un plato.",
  "Una palabra amable abre más puertas que una llave.",
  "Si ves a alguien triste, siéntate con él un rato. A veces eso es todo lo que hace falta.",
  "Gracias por existir, caminante. No lo escuchas seguido, pero alguien tenía que decírtelo."],
"hospitable": [
  "Tengo pan, queso y una cama con manta de lana. No es mucho, pero es de buena gana.",
  "Un viajero cansado vale más que un tesoro: trae historias.",
  "No te vayas sin probar el guiso. Y llévate un poco para el camino.",
  "Si cambias a lobo y tienes frío, toca mi puerta. La chimenea no distingue pelaje."],
"merchant": [
  "Un buen trato deja contentos a los dos. Si uno sale perdiendo, no era buen trato.",
  "Tengo cosas que no sabías que necesitabas. Es mi mayor talento.",
  "La calidad se paga. Lo barato sale caro, y lo caro... también, pero al menos luce bien.",
  "Para mis clientes lobunos hay un descuento secreto. Pero no se lo cuentes a los de dos patas."],
"opportunist": [
  "Si ves un problema, véndele la solución al que lo tiene. Esa es mi filosofía.",
  "¿Sabes quién gana cuando todos pelean? El que vende palos. Qué dato, ¿no?",
  "No digo que me aproveche. Digo que sé reconocer una buena ocasión cuando pasa.",
  "Un lobo con broche mágico... ¡qué potencial! No hablo de usarte. Solo de colaborar. Rentablemente."],
"fearful": [
  "Ayer vi una sombra en la ventana. Era mi sombra. Aun así, me asusté.",
  "En el bosque hay cosas que no entiendo, y lo que no entiendo me da miedo.",
  "Dormir con la luz encendida no es cobardía: es prevención.",
  "Un lobo conmigo... qué suerte. O qué peligro. Aún no sé. Pero qué suerte, mejor decir suerte."],
"superstitious": [
  "Si se te cae la sal, tírala por encima del hombro izquierdo. Siempre lo hago.",
  "Un gato negro cruzó mi camino. Volví a casa y me quedé en cama.",
  "No cuentes tus pasos en el bosque de noche. Se enojan las sombras.",
  "Los lobos que hablan traen suerte. O desgracia. Aún no lo decido. Mejor te doy pan, por si acaso."],
"skeptic": [
  "Me dicen que hay fantasmas en el claro. Fui. Solo había niebla. Y frío.",
  "Si un milagro es real, resiste el escrutinio. Y los míos casi nunca resisten.",
  "Las historias se ponen mejores cuando las repiten. Y menos ciertas.",
  "Un lobo que habla. Mmm. Aún dudo, pero qué bien actúas."],
"rational": [
  "Todo lo que veo tiene una causa. Incluso cuando la causa es un lobo mágico.",
  "Hice una lista de pros y contras sobre salir de casa. Salgo en un rato.",
  "No digo que no existan los espíritus. Digo que no hay evidencia suficiente. Todavía.",
  "Cambias de forma sin gritar ni sufrir. Seguramente hay una regla. ¿Me dejas medirte la cola?"],
"rebel": [
  "Me dijeron que no cantara en la plaza. Cantaré más fuerte.",
  "Las normas son sugerencias que alguien escribió con mucha seriedad.",
  "No quiero ser parte del rebaño. Quiero ser el que abre la tranca.",
  "Un lobo entre humanos: eso es desobedecer la regla más vieja. Me caes de maravilla."],
"questioner": [
  "¿Por qué el pan sube? ¿Por qué la luna baja? ¿Por qué nadie se hace estas preguntas?",
  "Si todos opinan lo mismo, alguien no está pensando.",
  "Una pregunta bien hecha vale más que cien respuestas apuradas.",
  "¿Siempre fuiste lobo, o fue algo que elegiste? ¿Y si cambias, sigues siendo tú? Disculpa, son muchas."],
"ambitious": [
  "Mi puesto de hoy es el comienzo. Mañana, el pueblo; pasado, el valle.",
  "No quiero ser rico. Quiero ser recordado. Lo segundo cuesta más.",
  "Los que se conforman nunca llegan a la cima. Yo ya compré las botas.",
  "Alguien con tus talentos junto a alguien con mi plan... Los dos saldríamos ganando. Piénsalo."],
"manipulative": [
  "Dar la razón al principio facilita pedir todo al final. Es una técnica.",
  "No miento. Solo ordeno la verdad según lo que me conviene.",
  "La gente hace lo que quiero, y además cree que lo pensó. Es muy conveniente.",
  "Dime, lobo amigo, ¿qué te hace falta? Quizás yo lo tenga. Y quizás tú tengas algo que me haga falta a mí."],
"wise": [
  "Cada cana cuenta una historia. Yo ya me quedé sin espacio para tantas.",
  "El que escucha antes de hablar rara vez se arrepiente de sus palabras.",
  "La paciencia es la llave que abre casi todas las puertas. Las otras puertas no valen la pena.",
  "Tu doble forma es un puente entre dos mundos. Cruza con respeto, y volverás con más sabiduría."],
"melancholic": [
  "Hay días en que escucho una música que nadie más oye. Creo que es el recuerdo.",
  "Las fiestas me ponen sentimental. Tanta gente, y todos me recuerdan a alguien que no está.",
  "Miro la nieve y me pregunto si algún día dejaré de extrañar.",
  "Cuando eres lobo, ¿se te olvidan las penas? Ojalá. Si es así, no lo cuentes: me daría envidia."],
"joker": [
  "¿Cuál es el pan más cariñoso? ¡El abrazo de pan! Esperaba una risa. Qué difícil público.",
  "Si la vida te da limones, pídeme un poco de sal y tequila... ¿no hay? Ah.",
  "Una vez se me cayó el sombrero y me aplaudieron. Desde entonces lo tiro a propósito.",
  "Ser lobo por la noche y persona de día... ¡Eres un chiste con dos finales! Qué talento."],
"jealous": [
  "Tu pan siempre sale más dorado que el mío. No es justo. O sí, pero no me gusta.",
  "No me importa lo que dicen de mí. Me importa lo que dicen de ti. Y es mucho.",
  "Todos tienen un amigo. A mí me tocó la envidia. Es muy fiel.",
  "Que seas lobo ya es demasiado. Que además te quieran... ¡qué abuso!"],
"benevolent": [
  "Si tienes sueño, ahí hay un banco. Si tienes hambre, aquí hay pan. Y si tienes ambas, pasa.",
  "Hacer el bien no necesita testigos. Los testigos solo lo hacen más ruidoso.",
  "Mis manos están hechas para dar. Las de otros, quizás para recibir. Así se completa el círculo.",
  "Cuida tu corazón de lobo, caminante. El bosque necesita gente como tú."],
"selfish": [
  "No es que no quiera ayudar. Es que calculé lo que cuesta, y no me conviene.",
  "Primero yo, luego yo otra vez. Después, quizá, alguien más.",
  "Compartir es para quien tiene de sobra. Yo vivo con lo justo, y con ganas de más.",
  "Un lobo útil... ¿me prestarías tu fuerza para mover unos sacos? Gratis, claro. Para ti, es un honor."],
"coward": [
  "Mejor huir hoy y contarlo mañana. Así funciona mi plan de vida.",
  "No soy cobarde, soy cuidadoso. Con un miedo muy, muy atento.",
  "Si hay un ruido en el establo, mejor que vayas tú. Eres más grande. Y más peludo.",
  "Siendo tú un lobo y yo un hombre cobarde, formamos una dupla excelente. Tú muerdes, yo me escondo."],
"brave": [
  "Ni los monstruos de la noche me hacen retroceder. Quizás las ardillas, pero eso es otra cosa.",
  "Cada cicatriz que tengo es una historia. Tengo bastantes historias.",
  "Prefiero equivocarme por actuar que arrepentirme por callar.",
  "Si nos toca pelear lado a lado, no me quedaré atrás. Esa es mi promesa."],
"loyal": [
  "Quien confía en mí tiene mi espada, mi pan y mi silencio.",
  "Hay amigos de verano y amigos de invierno. Yo soy de los segundos.",
  "Tardé en ganarme la confianza del pueblo. No voy a perderla por nada.",
  "Si alguna vez te persiguen, mi puerta estará abierta. Y mi boca, cerrada."],
"traitor": [
  "Si alguna vez te doy la espalda, será porque tenía una buena razón. Para mí.",
  "La lealtad es una moneda. A veces vale más que otras.",
  "Todos me ven sonriendo. Nadie ve lo que cuento por dentro.",
  "Yo, jamás te vendería. Pero dime, ¿cuánto crees que vale tu secreto? Curiosidad, nada más."],
"solitary": [
  "El silencio me ha enseñado más que mil conversaciones.",
  "Mi casa está algo lejos del pueblo. Fue a propósito.",
  "No me aíslo; elijo mi compañía. Y suele ser pocas cosas: un libro, un fuego, una tetera.",
  "Los lobos también andan solos, ¿no? Entonces nos entendemos. Eso ya es más de lo que logro con la mayoría."],
"sociable": [
  "¿Hay fiesta esta noche? ¿No hay? Entonces la organizo yo.",
  "Me conozco a todos los del pueblo. Y a sus perros. Y a los gatos, que me ignoran.",
  "Una charla corta se convierte en una amistad larga si le das tiempo.",
  "¡Un lobo parlante en la plaza! ¡La noticia va a correr como el viento! ¿Te importa si lo cuento?"],
"pacifist": [
  "Si dos pelean, yo me siento al medio con una sopa. Funciona más de lo que creerías.",
  "Una espada sin usar es la mejor espada. Es lo que cuelgo en la pared.",
  "He visto que el miedo causa más guerras que el odio. Por eso, siempre llevo pan.",
  "Que tus colmillos descansen, lobo. Aquí no hay enemigos esta noche."],
"conflictive": [
  "No empecé yo. Empezó él. O ella. O el viento, que me sopló raro.",
  "En este pueblo tengo cuatro enemigos y un perro que me ladra. Voy ganando.",
  "Si hay una discusión cerca, mis oídos la encuentran solos.",
  "Dos que gruñen se entienden. Dime a quién le gruñimos hoy."],
"healer": [
  "Toda herida cuenta algo. Yo solo escucho y vendo.",
  "Una infusión de menta y un buen abrazo curan más de lo que parece.",
  "La Flor Espíritu florece donde nadie la espera. Como la esperanza.",
  "Cuando vuelvas de tu forma lobuna, si te duele algo extraño, ven. Tengo ungüento para eso."],
"protector": [
  "Hago la ronda cada noche. Nadie me lo pidió. Alguien tenía que hacerlo.",
  "Si ven a un forastero, que me avisen. Primero hablo, luego decido.",
  "No me importa quién eres: en mi plaza nadie le hace daño a nadie.",
  "Tu forma de lobo y mi escudo... Formamos un buen muro, ¿no crees?"],
"adventurer": [
  "Una cicatriz por cada ciudad. Estoy llegando al final del brazo.",
  "No hay mejor sensación que despertar sin saber dónde dormirás mañana.",
  "Los mapas me aburren; me gusta que los caminos me sorprendan.",
  "¿Otro viajero con colmillos? Seguro tienes historias. Yo tengo una botella de sidra. Intercambiemos."],
"distrustful": [
  "Cuento mis monedas dos veces cuando alguien se va. Es costumbre, no ofensa.",
  "La amabilidad de un desconocido suele tener precio. Aún no lo sé, pero lo tiene.",
  "No es que no confíe en ti. Es que aún no te conozco lo suficiente para hacerlo.",
  "Un lobo conversador... ¿cómo sé que no eres un truco? Tendrás que ganarte mi confianza con el tiempo."],
"optimist": [
  "¡Siempre sale el sol! A veces tarda, pero sale.",
  "Si hoy sale mal, mañana sale mejor. Es matemáticas, creo.",
  "Cada persona que conozco es una posibilidad nueva. ¡Y tú eres una enorme!",
  "¡Un lobo parlante! ¡Qué maravilla! ¡Seguro hacemos grandes cosas juntos!"],
"pessimist": [
  "Si algo sale bien, seguro que es una trampa.",
  "Siempre llevo un paraguas, un abrigo y un testamento. Es lo prudente.",
  "No digo que todo vaya a salir mal. Digo que lo pienso. A menudo.",
  "Un lobo amable. Seguro viene un cazador detrás. Siempre hay un cazador detrás."],
"proud": [
  "Mi abuelo plantó ese roble y yo lo cuido. Pocos pueden decir tanto.",
  "Prefiero morir de hambre que mendigar. Mi apellido tiene historia.",
  "Mi trabajo se reconoce a la distancia. Y no necesito explicarlo.",
  "Un lobo que habla tan bien... debes ser de una gran familia. Yo también. Que conste."],
"humble": [
  "Todos tienen algo que enseñarme. Hasta el que no sabe que lo sabe.",
  "No necesito aplausos. Una sonrisa me alcanza.",
  "Si hice algo bien, fue gracias a quienes me ayudaron.",
  "Un honor conocerte, caminante. Perdona mi ropa; no me avisaron que hoy vendría alguien tan especial."],
}
