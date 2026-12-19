# El Espinoso — mod de terror (Minecraft 1.20.1, Forge 47.x) · estilo analog horror

## Compilar
JDK 17 → `gradlew build` (o subilo a GitHub: `.github/workflows/build.yml` compila solo).
Jar en `build/libs/sonriente-1.0.0.jar` → carpeta `mods` con Forge 47.x.

## Probar
Modo **Supervivencia**: `/summon sonriente:sonriente` o el huevo generador.
`/give @s sonriente:holy_water 16` y `/give @s sonriente:rosary`.

## La criatura
- **Gigante**: 4.2 bloques de alto. Cuerpo de gusano negro con espinas, cabeza de carne con agujas y pelos.
- **Cara en alta resolución** (la de tu foto) con ojos fijos y **boca deformada**, con efecto VHS (scanlines, aberración cromática, glitch). La mandíbula se abre de verdad.
- **Te mira fijo**: al detectarte se queda inmóvil mirándote ~4.5 s (música de tensión + tono de alerta), y después **carga a toda velocidad** (mucho más rápida que un jugador corriendo).
- También se congela mientras la mirás de frente, y se mueve rapidísimo cuando mirás para otro lado. Se teletransporta a tu espalda.
- **Ruidosa**: gritos (5 variantes) casi constantes, aullidos, estática de cinta, respiración, latido que se acelera.
- **Analog horror en pantalla**: cuando está cerca aparece estática de TV, scanlines, barra de tracking y "● REC / PLAY ►".
- Música: caja de música desafinada con efecto cinta VHS (ambiente), tema de persecución con tonos de alerta, y tema de la "mirada fija".
- Si te mata: **pantalla de muerte** con su cara a pantalla completa + grito brutal.

## Defensas
- **Agua bendita**: 3 botellas + balde de agua + lingote de oro + lapislázuli → 3. Se lanza; 35 de daño, fuego y paraliza.
- **Rosario**: `NSN / S S / _C_` (pepitas de oro, hilo, lingote de oro). En la mano la repele; click derecho = oración (paraliza 10 s en 20 bloques).

## Personalizar
Stats: `SonrienteEntity.createAttributes()`. Altura: `ModEntities` (hitbox) y `SonrienteRenderer.scale`.
Duración de la mirada fija: `startStare()` (90 ticks). Regenerar assets: `tools/*.py`.
