<div align="center">

<img src="docs/banner.png" alt="FocusLock" width="100%">

**Español** | [English](README.en.md)

Bloquea las apps que te distraen y administra tu tiempo como si fueran fichas de casino.

[![Release](https://img.shields.io/github/v/release/Danix29/FocusApp?label=release)](https://github.com/Danix29/FocusApp/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84)
![Kotlin](https://img.shields.io/badge/Kotlin-native-7F52FF)
[![MIT](https://img.shields.io/badge/license-MIT-555555)](LICENSE)

**[Descargar la última versión](https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk)**

</div>

## Índice

- [Qué es](#qué-es)
- [Pantallas](#pantallas)
- [Cómo funciona](#cómo-funciona)
- [Juegos](#juegos)
- [Jugar con amigos](#jugar-con-amigos)
- [Temas y ajustes](#temas-y-ajustes)
- [Instalar](#instalar)
- [Permisos y privacidad](#permisos-y-privacidad)
- [Arquitectura](#arquitectura)
- [Desarrollo](#desarrollo)
- [Limitaciones](#limitaciones)
- [Licencia](#licencia)

## Qué es

Eliges las apps que te comen el tiempo y cada día recibes un saldo para usarlas. Cuando se acaba, se cierran hasta la recarga. El saldo se puede apostar en el casino de la app, recuperar resolviendo retos o jugarte contra tus amigos. Sin anuncios, sin compras y sin dinero real.

## Pantallas

| Inicio | Bloqueo | Ajustes y temas |
|:---:|:---:|:---:|
| <img src="docs/screenshots/home.png" alt="Inicio" width="230"> | <img src="docs/screenshots/lock.png" alt="Bloqueo" width="230"> | <img src="docs/screenshots/settings.png" alt="Ajustes y temas" width="230"> |

| Blackjack | Ruleta | Con amigos |
|:---:|:---:|:---:|
| <img src="docs/screenshots/blackjack.png" alt="Blackjack" width="230"> | <img src="docs/screenshots/roulette.png" alt="Ruleta" width="230"> | <img src="docs/screenshots/friends.png" alt="Con amigos" width="230"> |

## Cómo funciona

```mermaid
flowchart LR
    A["Eliges apps"] --> B["Gastas saldo al usarlas"] --> C{"¿Queda saldo?"}
    C -- Sí --> B
    C -- No --> D["Pantalla de bloqueo"]
    D --> E["Reto: ganas minutos"] --> B
    B -.-> F["Casino o amigos: apuestas minutos"] -.-> B
    G["Recarga diaria"] --> B
```

## Juegos

| Juego | Reglas |
|---|---|
| Blackjack | Pago 1:1, empates para la banca, el crupier pide en 17 blando y su segunda carta va tapada. |
| Cara o cruz, Alto o bajo | Eliges lado antes de apostar. Probabilidad de acierto configurable. |
| Ruleta europea | Un solo cero; pagos ×2, ×3 y ×36. |
| Tragaperras | Tres rodillos, retorno teórico cercano al 95 %. |
| Póker (Jacks or Better) | Una mano y un descarte. |
| Bacará | Punto banco: jugador ×2, banca ×1,95, empate ×9. |
| Cálculo y Memoria | No se apuesta: ganas minutos, con un tope diario. |

La apuesta se retira al empezar. Las ganancias no suben el saldo por encima de cuatro veces el saldo diario.

## Jugar con amigos

Creas un perfil con apodo y código, sin email ni contraseña. Hay retos 1 contra 1 (moneda, dados o carta alta, caducan a las 48 h) y una mesa de blackjack en directo para 2 a 4 personas con 30 segundos por turno. El servidor reparte y decide.

## Temas y ajustes

Seis temas (Tapete, Medianoche, Burdeos, Claro, Carbón y Océano), música y efectos por separado, saldo diario, tope de retos, probabilidad de los juegos rápidos y hora de recarga. Las reglas cambian al día siguiente; la apariencia y el sonido, al momento.

## Instalar

1. Descarga [`FocusLock.apk`](https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk) o escanea el QR de **Compartir la app**.
2. Ábrela y activa el servicio de accesibilidad cuando te lo pida.
3. Las siguientes versiones se instalan solas. La primera vez Android pide permitirlo.

## Permisos y privacidad

| Permiso | Para qué |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Saber qué app está delante. No lee el contenido de la pantalla. |
| `INTERNET`, `ACCESS_NETWORK_STATE` | Buscar actualizaciones y jugar con amigos. |
| `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Instalar las actualizaciones de la propia app. |
| `RECEIVE_BOOT_COMPLETED` | Seguir buscando versiones tras reiniciar. |

El uso de tus apps y tu historial no salen del móvil. Solo si creas un perfil online se guardan en el servidor tu apodo, tus amistades, tus apuestas y sus resultados.

## Arquitectura

| Parte | Dónde |
|---|---|
| Detección y cobro de tiempo | `service/AppBlockerService.kt`, `service/BlockMonitor.kt` |
| Saldo, apuestas y recarga | `restrict/RestrictionManager.kt` |
| Reglas de los juegos | `games/` |
| Cliente online | `online/` |
| Actualizaciones | `update/` |
| Servidor (Supabase) y sus pruebas | `supabase/migrations`, `supabase/tests` |

## Desarrollo

Requiere JDK 17 y el SDK de Android.

```bash
git clone https://github.com/Danix29/FocusApp.git
cd FocusApp
./gradlew testDebugUnitTest assembleDebug
```

Publicar una versión: una vez, `scripts/setup-signing.ps1`; después, cada etiqueta `vX.Y.Z` la compila, firma y publica.

## Limitaciones

- Es una herramienta de autodisciplina: se puede desactivar desde los ajustes de Android.
- Hay un instante entre abrir la app bloqueada y la pantalla de bloqueo.
- En el modo online el saldo vive en cada móvil, así que un APK modificado podría mentir. Es un juego entre amigos.
- Una compilación local (`debug`) no puede actualizarse sobre una versión publicada.

## Licencia

Distribuido bajo la licencia [MIT](LICENSE).
