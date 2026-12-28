# Pandora (mod Fabric 1.21.1)

Java 21, mapeos Mojang, paquete `com.voley`, mod id `voley` (no cambiarlo: rompería los mundos; el nombre visible es Pandora). Rama `voley` del repo `mazablip/Cacharros` (rama huérfana). Versión actual: ver `build.gradle`.

## Contenido
Guía en el juego "Caja de Pandora" (`PandoraBoxItem`, `GuideScreen`, contenido en `Guide`, fondos e icono con `tools/guide.py`; libro + pluma): tres compartimentos (vóley, naturaleza, fantasía) con fichas y el mob en 3D; clic en un mob con la caja abre su ficha. Al añadir un mob u objeto, añadir su ficha en `Guide.SECTIONS` y los textos `guide.voley.<id>` en los tres idiomas.
Redes, pelotas (hinchables, de portal, de sculk, patrones), banco de pelotas, inflador, silbato, tiza (`ChalkItem`, `ChalkLineBlock`, `tools/chalk.py`; una línea por bloque en el borde izquierdo, medio o derecho según se apunte; shift + clic con la mano vacía la borra; las líneas perpendiculares que llegan a un borde se unen solas, salvo pintadas con shift, y shift + clic con la tiza las separa o une; con el encantamiento "Rúnico" pinta runas (`ChalkRuneBlock`) y un caballo rodeado por ellas, con hueco de 4 a 25 bloques, se vuelve pegaso con los colores del caballo, alas del color del cuerpo o al azar (50 %), y gasta las runas: `RuneCircle`), encantamiento "Racha ardiente", marcador de 2 bloques, delfín jugador (`VoleyDolphin`), pegaso y cuervo (`Crow`, `CrowModel`; textura con `tools/crow.py`; vuelo propio en `Crow.fly`; come semillas y huye de calabazas talladas y jack o'lantern a 12 bloques; sonidos con `tools/crow_sounds.py`; uno de cada mil nace blanco, con ojos azules; al volar arrastra a los cuervos cercanos en manada; se domestica dándole pipas de calabaza en la mano, sigue al dueño y con la mano vacía se queda; uno de cada cinco nace con algo brillante en el pico y lo suelta al coger semillas y también recoge brillantes del suelo (descansa 30 s tras soltar uno); al manso, agachado y con la mano vacía, se le sube al hombro izquierdo, al derecho y a la cabeza (3 máximo), y shift + clic en un bloque baja el último; aún sin aparición natural) y buitre (`Vulture`, `tools/vulture.py`; solitario, vuela mucho más alto, aletea lento y ataca a jugadores o mobs con 25 % de vida o menos; sonidos con `tools/vulture_sounds.py`; la carne podrida en el suelo lo hace bajar y se la come allí; se domestica con 32 piezas de carne de la mano, sigue al dueño o se queda; agachado y con la mano vacía se sube al brazo y ataca a quien el dueño golpee, luego vuelve; shift + clic en un bloque lo baja). También el ave fénix (`Phoenix`, `PhoenixModel`; enorme; `tools/phoenix.py` genera `PhoenixMesh.java` y las texturas, con vista previa sin Minecraft: `PYTHONPATH=tools python3 tools/phoenix.py --preview vista.png`; sonidos con `tools/phoenix_sounds.py`; inmune al fuego, rastro de llamas; se domestica con 8 de polvo de blaze y se monta con la mano vacía (shift + clic: quieto); montado, la tecla R (`key.voley.phoenix_fire`, `PhoenixBreathPayload`, `Phoenix.breathe`) echa una llamarada en cono (`PhoenixFire.blast`; dato sincronizado `BREATH`, llamas en el cliente con `PhoenixControls.flame`; posado no baja de 11°) hacia la mira; el cliente del jinete calcula el vuelo en `Phoenix.riddenFlight` (mirada, W/S/A/D, saltar sube, agacharse baja sin desmontar, sprint acelera, picar gana velocidad); cámara, inclinación y teclas en `CameraMixin`, `GameRendererMixin`, `TiltedMount` y `PhoenixControls`; al morir suelta 1-3 plumas (`phoenix_feather`), queda en cenizas (montículo irregular con palos carbonizados, brasas y una pluma, `ash_pile` en `tools/phoenix.py`; no mira a nadie) y renace a los 10 s, salvo que se mojen o sea `/kill`; sale solo con su huevo, en la sección Fantasía; si le golpean, 30 s enfadado volando alrededor y echando llamaradas, un fuego que no se apaga hasta mojarse, por `LivingEntityFireMixin`). También el gorrión (`Sparrow`, `SparrowModel`; el usuario lo llama "pichoncito"; estilo vanilla, un píxel de textura por píxel de modelo; `tools/sparrow.py` genera `SparrowMesh.java` y las texturas de macho y hembra, dibujadas cara a cara con mapas de letras, con vista previa `--preview`; sonidos con `tools/sparrow_sounds.py`; en la sección Naturaleza; anda a saltos, picotea; se acerca a quien lleve semillas y con una se domestica; sigue al dueño, con la mano vacía se duerme, agachado sube a la cabeza y luego a los hombros; acariciarlo sin domar da corazones; cae despacio; revolotea a ratos; aún sin aparición natural). Si el dueño de un buitre manso cae desde muy alto, `FallRescue` lo avisa: lo agarra en el aire, el jugador cuelga montado y lo devuelve al bloque del que cayó. Lo común de las aves (vuelo, doma, seguir, posarse en el jugador, huevos y crías) está en `FlyingBird` y `FlyingBirdRenderer`. Cuervo y gorrión posados se dibujan como capa del jugador (`PerchedBirdsLayer`), no como entidad. Las mandadas a quedarse se echan (`sat()`/`sit()`, postura en cada modelo; el fénix con shift + clic). Con jinete el modelo del fénix no sube ni baja. El buitre rescata también en creativo sin volar y aunque esté echado (caída de 8 o más). Cuervo, buitre y gorrión ponen huevo cada 5-10 minutos (`voley:crow_egg`, `vulture_egg`, `sparrow_egg`; no confundir con `*_spawn_egg`; iconos con `tools/eggs.py`), se lanzan como el de gallina (`BirdEggItem`, `BirdEgg`, también en dispensador) y a veces sale una cría (1/8, y 1/32 de cuatro), que crece en 20 minutos; el fénix no pone.

Pestaña creativa: secciones en `TabSections.SECTIONS`; cada una tiene título `itemGroup.voley.section.<id>` y barra `textures/gui/section/<id>.png` (162x18, generadas por `tools/banners.py`). El dibujo y el bloqueo de clics están en `mixin/CreativeSectionsMixin`.

Pegaso (`Pegasus extends Horse`, todo en `src/main/java/com/voley/`):
- Cuerpo = `HorseModel` vanilla teñido en runtime (`PegasusTextures`). Alas propias: `PegasusWingsModel` + `WingStyle` (0 plumas natural; 1-3 murciélago/mariposa/libélula solo con el editor creativo, nunca salen al azar).
- Genes: pelo, crin, alas (paleta de 20 elegibles, la mitad pastel, más 14 colores exactos de caballo en los índices 20-33), marcas (0-4), forma de ala, stats 0-15 (velocidad, salto, vuelo, estamina).
- Vuelo autoritativo en servidor: `handleStartJump` despega; el cliente mueve en `travel`. Estamina = `flightLeft`, sincronizada en `STAMINA_NOW`. Rumbo suave (`YAW_RATE`, `PITCH_RATE`, campo `flightYaw` porque el juego reescribe la rotación al montar).
- Jinete: `PegasusSeat` + mixins en `com.voley.mixin` (`voley.mixins.json`) giran el dibujo del jinete con el pegaso y abren la vista en el acelerón.
- Sin jinete en el aire planea despacio hasta el suelo. Alas: postura de reposo y abierta en `PegasusWingsModel`.
- UI: `PegasusHud` (alitas de estamina como las burbujas), `PegasusDnaMenu/Screen` (analizador), `PegasusEditorMenu/Screen` (editor creativo, ids de botón < 127), `PegasusUi` (dibujo común).

## Flujo de trabajo (IMPORTANTE)
El sandbox NO compila Minecraft. Se compila y prueba en GitHub Actions (`.github/workflows/build.yml`):
1. Subir versión en `build.gradle` y `src/main/resources/fabric.mod.json`.
2. `git add -A && git commit && git pull --rebase origin voley && git push origin voley`.
3. CI compila, ejecuta `./gradlew runShots` (cliente real bajo xvfb + `src/testmod/java/com/voley/test/Shots.java`) y vuelve a commitear `dist/` (jar, `build.log`, `test.log`, `shots/*.png`).
4. Esperar con `sh tools/wait_voley.sh` (hay que ajustar la ruta `cd` a tu clon). Mirar `dist/test.log` (`SHOTS PASS/FAIL`) y las capturas.
5. Entregar `dist/pandora-<ver>.jar` más las capturas útiles.

Notas:
- `gh` no tiene login, pero `git push` funciona.
- El CI solo se dispara si cambian archivos fuera de `dist/`: un commit vacío no lo lanza.
- Un `429` de Maven es temporal: cambiar un archivo trivial y volver a subir.
- Si falla el test pero compila el main, el error está en `Shots.java`.
- No se pueden ver las capturas sin pedirlas con `Read` sobre el PNG: gastan contexto; leer solo las necesarias.

## Tests (`Shots.java`)
Helpers: `then(delay, Runnable)` hilo de render, `server(delay, Runnable)` hilo de servidor, `cmd(delay, comandos...)` (usar selectores `@a`), `shot(delay, nombre)`, `check(delay, nombre, BooleanSupplier)`. Estáticos para pasar valores entre pasos: `PEG`, `OK_A/B/C`, `NUM`, `NUM2`. Jugador en `0.5 -60 -0.5`. `TestInput` simula teclas de jinete. Los guiones se encadenan al final del script principal (`pegasusScript`).

## Datos de la API 1.21.1 ya aprendidos
- `HorseRenderer` es final: extender `AbstractHorseRenderer`.
- El servidor llama a `handleStartJump(int)` al soltar el salto; `onPlayerJump` es solo cliente.
- Las pestañas creativas rechazan stacks duplicados (se distinguen con CUSTOM_DATA).
- Ids de botón de menú viajan como byte.
- En `setupRotations` +x es la derecha de la entidad y el frente es -z; en capas (`render` de `RenderLayer`) ya está volteado (y hacia abajo).
- `Entity#getBlockEntity` es null fuera del hilo del servidor.
- Textura del caballo vanilla: patas en x>=48, y 21-36; ojos fijos; silla en `y<22 && x>=26`.

## Herramientas (`tools/`)
- `wait_voley.sh`: espera el commit del CI y resume resultados.
- `sheet_voley.py`: hoja de contacto de capturas.
- `wings.py` (alas de plumas), `wings_thin.py` (murciélago, mariposa, libélula: dibujo continuo, una celda UV por columna; `python3 tools/wings_thin.py vista.png` da una vista cenital).
- `banners.py`: barras de sección de la pestaña creativa.

## Preferencias del usuario
Hispanohablante. Responde en español, muy breve ("modo caveman"): respuesta primero, sin relleno; lo que se guarda en archivos o commits va en español normal. Sé honesto sobre qué se probó y qué no. Entrega cada versión como jar más capturas. Si el usuario aporta modelos o texturas, úsalos tal cual para gastar menos tokens.
