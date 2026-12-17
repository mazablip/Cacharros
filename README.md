# Tres Cacharros (Fabric, Minecraft 1.21.1)

Probado con una prueba automática dentro del juego (un jugador). No se ha probado en servidor.

## Objetos

| Objeto | Controles | Receta (mesa 3x3, filas separadas por /) |
|---|---|---|
| Gancho de escalada | Clic: lanzar o soltar. Saltar: recoger cuerda. Agacharse: dar cuerda. W: coger impulso. Enganchar un bicho lo arrastra hacia ti. | `_II / _CI / C__` (I lingote de hierro, C cadena) |
| Martillo sísmico | Clic en el suelo: gran salto. Clic en el aire: picado. Cuanto más alto caes, mayor la onda. No rompe bloques. | `IBI / ISI / _S_` (I lingote, B bloque de hierro, S palo) |
| Guante gravitatorio | Clic: agarrar bicho, bloque o TNT. Clic otra vez: lanzar. Agachado + clic: soltar. | `_E_ / LRL / _L_` (E perla de ender, R bloque de redstone, L cuero) |

También están en la pestaña creativa "Herramientas".

Combo: engánchate alto, cambia al martillo y cae en picado.

## Mobs

- **Bombucho:** te persigue a saltos, enciende la mecha y explota. No rompe bloques. Si lo lanzas con el guante, explota al chocar. Suelta pólvora.
- **Ladronzuelo:** te roba lo que llevas en la mano y huye. Un golpe le hace soltarlo. Suelta esmeraldas.

Aparecen en el mundo normal (no en pacífico) y tienen huevo generador en la pestaña creativa.

## Dragón de brasa

Huevo: receta `_B_ / GEG / _B_` (B polvo de blaze, G bloque de oro, E huevo), o la pestaña creativa.
Dale carne hasta que salgan corazones. Clic para montar; agachado + clic para que se siente.

| Control | Acción |
|---|---|
| Saltar | Despegar y ganar altura |
| Mirar | Dirigir; hacia abajo es picado y acelera |
| W / S | Acelerar / frenar (hasta quedar suspendido) |
| A / D | Desplazarse de lado |
| Correr | Turbo (barra azul) |
| R | Aliento de fuego (barra naranja) |
| Agacharse | Desmontar (en el aire caes despacio) |
| Saltar (cada pulsación) | Aletazo potente (gasta turbo) |
| A A / D D | Tonel: esquiva lateral |
| G | Rugido: empuja y debilita monstruos cercanos |

El fuego prende bloques si la regla `mobGriefing` está activada.

## Pechera Sandevistan (1.8.0)

Pulsa **V** con la pechera puesta: el servidor se congela 30 segundos (como `/tick freeze`) y solo te mueves tú, con Velocidad III y Prisa III. Dejas una estela cian y magenta. Los golpes que das no se aplican hasta que el tiempo vuelve: se acumulan y caen de golpe. Enfriamiento de 2 minutos. Receta: netherita, chispas, estrella del Nether y esencia espectral. En multijugador el tiempo se detiene para todos menos para el portador.

## Alienita (1.7.0)

Alienígena tímida de muslos enormes. Huye de los jugadores salvo que lleves pescado en la mano. Dale pescado para domesticarla (1 de cada 3 intentos). Domesticada: te sigue, da patadas con mucho empuje a monstruos y a lo que te ataque, salta muy alto y aguanta las caídas. Pescado la cura, Shift+clic la sienta, clic vacío la acaricia. Hay 4 colores de piel. Aparece en cerezos, bosques de flores, prados, desiertos y campos de hongos.

## Banco de reparación (1.6.0)

Bloque con interfaz propia: pon el objeto en la primera casilla y un material en la segunda, pulsa **Reparar**. Sin XP y sin coste acumulado. Material propio del objeto: +25%. Chispa cristalizada: +50% a cualquier objeto. Esencia espectral: +100%. Receta: hierro, chispas y bloque de hierro.

## Armaduras y Chispín (1.5.0)

- **Armadura de Tormenta** (chispas + hierro): con las 4 piezas, Velocidad I (Fuerza I en tormenta), chispas que electrocutan al correr y descarga de rayo al atacante cuando te golpean.
- **Armadura Espectral** (esencia espectral + amatista): visión nocturna, sin daño de caída, planeo agachado en el aire y 20% de esquivar cualquier golpe.
- **Esencia espectral**: membrana de fantasma + fragmento de amatista (da 2).
- **Chispín**: erizo eléctrico. Si lo golpeas se hace bola, rueda y electrocuta. Suelta chispas cristalizadas.

## Fantasmitas

Aparecen de noche o en la oscuridad (también hay huevo en la pestaña creativa). Son tímidos: se tapan la cara si los miras.
Ofréceles una **vela** para ganártelos (puede hacer falta más de una).

- Clic con la mano vacía: caricia. Agachado + clic: se queda quieto o vuelve a seguirte.
- Clic con un tinte: cambia de color (tinte blanco: vuelve al original).

## Pestaña del inventario

En creativo hay una pestaña propia, "El Taller de Cacharros" (está en la segunda página, flecha `>`).

## Compilar

1. Instala el JDK 21 (por ejemplo, Temurin).
2. Abre una terminal en esta carpeta.
3. Windows: `gradlew.bat build`. Mac o Linux: `./gradlew build`.
4. El mod queda en `build/libs/cacharros-1.8.0.jar` (no el que termina en `-sources`).

Sin instalar nada: sube la carpeta completa (incluida `.github`) a un repositorio de GitHub.
La pestaña Actions compila y deja el `.jar` como artefacto descargable.

## Instalar

1. Instala Fabric Loader para 1.21.1.
2. Copia en la carpeta `mods` este `.jar` y Fabric API para 1.21.1.

En servidor dedicado pon `allow-flight=true` en `server.properties`, o puede expulsarte al colgarte del gancho.


