# Voley

Mod de Fabric 1.21.1. Redes de vóley en los 16 colores de tinte.

- **Tender la red:** con una red en la mano, clic derecho en una valla (o muro) y luego clic derecho en otra. Deben estar en línea recta y a la misma altura (de 2 a 24 bloques). La red queda tendida entre las dos, con colisión.
- **Teñir:** clic derecho en la red con otro tinte.
- **Quitar:** golpéala. Si una de las vallas desaparece, la red cae.
- **Recetas:** 5 hilos + 1 tinte (forma `SSS` / `SDS`). Una red + un tinte cambia su color.

## Pelota de vóley (1.1.0)

16 diseños, uno por tinte, con patrones distintos (clásica azul y amarilla, playa, rayas en espiral, paneles…). Se ve como un pequeño bloque de esquinas recortadas y rueda según se mueve.

- **Colocar:** clic derecho en el suelo. En el aire, clic derecho = saque.
- **Golpear:** clic izquierdo; sale hacia donde miras (más fuerte con el ataque cargado, corriendo o en salto/remate).
- **Subirla:** Shift + clic izquierdo la lleva a la altura de tu cabeza para poder rematarla.
- **Toque de dedos:** clic derecho. **Recoger:** Shift + clic derecho.
- Rebota en el suelo y en las paredes, flota en el agua, choca con la red y pasa por encima si va alta. Cuenta los toques seguidos.
- **Receta:** 5 cuero + 1 tinte. Una pelota + un tinte cambia el diseño.

Compilado: `voley-1.2.0.jar`.


## Mesa de pelotas (1.2.0)

Receta: 8 tablones + 1 pelota en el centro. Clic derecho para abrir la interfaz.

- **Ranuras:** pelota, tres tintes (las tres franjas, en orden) y resultado.
- **Sin tintes:** la misma pelota con los ajustes de las barras.
- **Un tinte:** el diseño clásico de ese color (las 16 pelotas de siempre salen de aquí; solo la blanca se fabrica).
- **Dos o tres tintes:** pelota personalizada con esas franjas (si falta una, blanca). Gasta un tinte de cada ranura usada.
- **Barras (0-100, 50 = normal), para Saque y para Remate por separado:**
  - *Peso:* gravedad x0.5 a x2; además rebota menos y sale más lenta al golpearla.
  - *Suelo:* rozamiento en el suelo (cuanto más alto, más resbala).
  - *Aire:* resistencia del aire.
- *Saque* vale para el saque, los golpes normales, subirla y los toques de dedos; *Remate* para el golpe dado en salto, cayendo.
- Se arrastra la barra, rueda del ratón o flechas (±5). Al poner una pelota, sus ajustes pasan a las barras.

## Inflador, delfín, silbato y patrones (1.3.0 - 1.5.0)

- **Inflador**: cambia el tamaño de la pelota (0 a 4). El tamaño es solo visual y de hitbox: la pelota vuela igual que una normal.
- **Delfín jugador**: juega en el agua y devuelve la pelota; si queda en tierra, busca el agua más cercana a saltos.
- **Silbato**: clic derecho en el delfín y luego en una valla de una red; el delfín calcula el golpe para pasar siempre por encima de esa red. Shift + clic en el delfín borra la red.
- **Patrones** (ranura nueva de la mesa, no se gastan): playa, lunares, espiral y peculiar. Solo la pelota básica los admite. Sin patrón quedan las rayas de siempre.
  - **Peculiar** acepta exactamente un tinte y da una pelota distinta según el color (amarillo = huevo, verde = cabeza de creeper, y 14 más).
