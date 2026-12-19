# El Espinoso — mod de terror para Minecraft 1.20.1 (Forge 47.x)

## Compilar
JDK 17 → `gradlew build` (o subilo a GitHub; el workflow `.github/workflows/build.yml` compila solo).
El jar queda en `build/libs/sonriente-1.0.0.jar` → carpeta `mods` con Forge 47.x.

## Probar
Modo **Supervivencia**: `/summon sonriente:sonriente` o el huevo generador.
Items: pestaña Combate (Agua bendita) y Herramientas (Rosario), o `/give @s sonriente:holy_water 16` y `/give @s sonriente:rosary`.

## La criatura
- Gusano negro de 5 segmentos con espinas, brazos finos, cabeza de carne roja con agujas, ojos saltones y mandíbula enorme con dientes.
- **Muy rápida** (te alcanza corriendo). Se congela solo mientras la mirás directamente.
- Gritos constantes (5 variantes + chillidos + aullidos), latido, susurros, música inquietante (caja de música desafinada) y tema de persecución.
- Al verla: jumpscare a pantalla completa + grito + oscuridad. Se teletransporta a tu espalda.
- **Si te mata: PANTALLA DE MUERTE** con su cara a pantalla completa, temblando, y un grito brutal.

## Cómo defenderte
- **Agua bendita** (3 botellas de vidrio + balde de agua + lingote de oro + lapislázuli → 3): se lanza (click derecho). Daño 35, fuego y paraliza 8 s.
- **Rosario** (hilo y pepitas de oro, ver receta `NSN / S S / _C_`): en la mano la repele y la quema; click derecho = oración, la paraliza 10 s en 20 bloques y te da resistencia (enfriamiento 20 s, 24 usos).

## Personalizar
Vida, velocidad y daño: `SonrienteEntity.createAttributes()`. Spawn: `data/sonriente/forge/biome_modifier/sonriente_spawns.json`.
Regenerar assets: `tools/gen_texture.py`, `tools/gen_sounds.py`, `tools/gen_gui_items.py`.
