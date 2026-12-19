# El Sonriente — mod de terror para Minecraft 1.20.1 (Forge 47.x)

## Cómo compilarlo (una sola vez)
1. Instalá **JDK 17** (Temurin/Adoptium).
2. Abrí una terminal en esta carpeta y corré:
   - Windows: `gradlew.bat build`
   - Linux/Mac: `./gradlew build`
3. El mod queda en `build/libs/sonriente-1.0.0.jar` → copialo a la carpeta `mods` de tu Minecraft 1.20.1 con **Forge 47.x** (47.1.0 o más nuevo).

Para probarlo desde el IDE: `gradlew runClient` (o importá el proyecto en IntelliJ / Eclipse como proyecto Gradle).

## Cómo probarlo
- Modo **Supervivencia** (en creativo no te ataca): `/summon sonriente:sonriente` o el *Huevo generador de El Sonriente* (pestaña Huevos).
- De forma natural aparece muy de vez en cuando en el Overworld, solo en oscuridad, y nunca más de uno cerca.

## Qué hace
- **Se congela cuando lo mirás** y se mueve rápido cuando mirás para otro lado (estilo Weeping Angel).
- Al verlo por primera vez: **grito de susto**, pantalla oscura (efecto Oscuridad) y náuseas si está cerca.
- Te caza a través de paredes, abre puertas, y si estás lejos **se teletransporta a tu espalda** cuando no lo ves.
- **Música dinámica**: ambiente oscuro cuando está cerca, tema de persecución cuando te caza.
- **Latido** que se acelera cuanto más cerca está, susurros, respiración, risa, pasos húmedos, gritos al atacar/herir/morir.
- Mandíbula animada: sonrisa entreabierta → boca totalmente abierta gritando; brazos estirados al perseguir.
- Cara pálida con **brillo tenue visible en la oscuridad**.

## Optimización (sin lag)
- Modelo de solo 12 cubos, textura de 128x64, sin dependencias (no usa GeckoLib).
- La lógica pesada corre cada 5 ticks, solo recorre jugadores (no escanea entidades), y un solo Sonriente a la vez por zona.
- Sonidos largos (música) en modo *stream*; todo el audio pesa ~900 KB.

## Personalizar
- Vida / velocidad / daño: `SonrienteEntity.createAttributes()`.
- Frecuencia de aparición: `data/sonriente/forge/biome_modifier/sonriente_spawns.json` (`weight`). Para desactivar el spawn natural, borrá ese archivo.
- Textura: `tools/gen_texture.py` (o editá el PNG). Sonidos: `tools/gen_sounds.py` (o reemplazá los .ogg).
