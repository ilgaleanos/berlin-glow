# Berlin Glow

Widget de pantalla de inicio para Android con el diseño de la esfera "Berlin Glow": un reloj Mengenlehreuhr (reloj de Berlín) con lámparas en degradado y resplandor, inspirado en el diseño generado en `../src` (prototipo Python).

## Qué muestra

- Fila de 7 lámparas: día de la semana (amarillo = pasado, rojo = hoy).
- Horas en grupos de 5 y de 1 (lámparas rojas).
- Minutos en grupos de 5 (11 lámparas, con rojas en las posiciones 3, 6 y 9) y de 1 (lámparas amarillas).
- Fecha completa en una sola línea ("3 de diciembre de 2026"), sin día de la semana.
- Fondo transparente: el widget se mezcla con el fondo de pantalla.

## Cómo se lee la hora

No son dígitos: se suman las lámparas encendidas de cada fila.

- Horas x5 (2 encendidas) × 5 + Horas x1 (4 encendidas) = 14
- Minutos x5 (5 encendidas) × 5 + Minutos x1 (1 encendida) = 26
- → 14:26

## Arquitectura

- `BerlinClockLogic.kt`: qué lámpara va encendida/apagada y de qué color, a partir de la hora.
- `BerlinLayout.kt`: posición y tamaño de cada lámpara, escalado proporcionalmente al tamaño real del widget.
- `LampRenderer.kt`: dibuja cada lámpara (gradiente, resplandor, borde) sobre un `Canvas`.
- `BerlinWidgetProvider.kt`: arma el `Bitmap` completo y lo entrega al `RemoteViews` del widget; programa el refresco exacto al segundo 0 de cada minuto con `AlarmManager` (sin requerir el permiso especial de alarmas exactas).
- `PinActivity.kt`: atajo para pedirle al launcher que fije el widget (no siempre funciona en MIUI; el camino confiable es agregarlo a mano desde el selector de widgets).

## Limitación conocida

Un widget de pantalla de inicio en Android no puede redibujarse en vivo cada segundo sin gastar batería de forma desproporcionada (exigiría un servicio en primer plano). Por eso se actualiza una vez por minuto, exactamente en el segundo 0.

## Build

```
./gradlew assembleDebug
```

Requiere Android SDK (compileSdk 36, minSdk 26) y AGP 9.1.0 (Kotlin incluido, sin plugin de Kotlin separado).
