<div align="center">

<img src="docs/hero-banner.png" alt="FocusLock — bloqueador de apps Android nativo" width="100%" />

<br /><br />

![Android](https://img.shields.io/badge/Android-Kotlin-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0D0F16)
![Kotlin](https://img.shields.io/badge/Kotlin-Nativo-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=0D0F16)
![Privacy](https://img.shields.io/badge/Sin-anuncios_ni_cuentas-10B981?style=for-the-badge&labelColor=0D0F16)
[![License: MIT](https://img.shields.io/badge/License-MIT-7F52FF?style=for-the-badge&labelColor=0D0F16)](LICENSE)

<p>
  <a href="#qué-hace">Qué hace</a> ·
  <a href="#cómo-funciona">Cómo funciona</a> ·
  <a href="#los-juegos">Los juegos</a> ·
  <a href="#compilar-desde-el-código">Compilar</a> ·
  <a href="#permisos-y-privacidad">Privacidad</a>
</p>

</div>

---

App Android nativa (**Kotlin**) que bloquea las apps que te distraen. Para volver a usarlas tienes que **ganarle a la casa en un reto cognitivo o Blackjack** — todo **local**, sin anuncios ni cuentas. Internet solo se usa para buscar y descargar actualizaciones.

## 🔄 Flujo interno

```mermaid
flowchart LR
    AS["AppBlockerService<br/>(AccessibilityService)"] --> RM["RestrictionManager<br/>(cupos y cooldowns)"]
    RM --> BO["BlockOverlayActivity<br/>(pantalla de bloqueo)"]
    BO --> G["BlackjackActivity /<br/>SimpleGameActivity"]
    G --> DB[("HistoryDb (SQLite)<br/>+ SharedPreferences")]
```

---

## Qué hace

- **Saldo diario:** cada día tienes 30 minutos (configurable) para las apps que elijas. Solo se gastan mientras las usas.
- **Apuestas:** juega 1, 5, 10 minutos o todo en Blackjack, Cara o Cruz o Alto o Bajo.
- **Retos:** gana minutos extra resolviendo cálculo mental, con un tope diario.
- **Apps seguras (`SafeApps`):** llamadas y herramientas críticas nunca se bloquean.
- **Mesa de casino:** cartas, moneda y dado animados, con música y efectos propios (`scripts/generate_audio.py`) que se pueden silenciar.
- **Historial local** en SQLite.

## Características

| Módulo | Archivo principal | Responsabilidad |
|---|---|---|
| Detección | `service/AppBlockerService.kt` | Detecta apertura de apps restringidas |
| Reglas | `restrict/RestrictionManager.kt` | Saldo diario, apuestas y minutos ganados |
| Juegos | `games/BlackjackGame.kt`, `games/QuickGame.kt` | Lógica de retos para desbloquear |
| Persistencia | `data/HistoryDb.kt`, `data/Prefs.kt` | SQLite local y preferencias |
| Interfaz | `ui/*.kt` + `res/layout/*.xml` | Pantalla principal, selección, overlay, ajustes e historial |

## Cómo funciona

El servicio de accesibilidad observa qué app está delante. Si está en tu lista, descuenta saldo mientras la pantalla está en uso y, al llegar a cero, lanza `BlockOverlayActivity`. El saldo se recarga a la hora de reinicio y los cambios de ajustes se aplican al día siguiente.

## Los juegos

- **Blackjack:** pago 1:1, empates para la banca, el crupier pide en 17 blando y su segunda carta está boca abajo hasta el final. La apuesta se retira al repartir: salir a media mano la pierde.
- **Cara o Cruz / Alto o Bajo:** probabilidad de acierto configurable.
- **Ruleta europea:** un solo cero; pagos ×2, ×3 y ×36.
- **Tragaperras:** tres rodillos, retorno teórico cercano al 95 %.
- **Póker (Jacks or Better):** una mano, un descarte.
- **Bacará:** punto banco; jugador ×2, banca ×1,95, empate ×9.
- **Memoria:** completa las parejas en 10 turnos para ganar minutos.

Las ganancias no suben el saldo por encima de cuatro veces el saldo diario.

## Jugar con amigos

Perfil con apodo y código (sin email). Dos modalidades: **retos 1 contra 1** (moneda, dados o carta alta; caducan a las 48 h) y **mesa de blackjack** en directo para 2 a 4 jugadores, con 30 s por turno.

El servidor es un proyecto Supabase (`supabase/migrations`). Las tablas no están expuestas: solo se accede por funciones que comprueban el secreto del jugador, y el servidor reparte y decide. El saldo vive en cada móvil, así que un APK modificado podría mentir sobre él: es un juego entre amigos, no un sistema antitrampas. Para probar las reglas, ejecuta `supabase/tests/online_test.sql` en el editor SQL; termina con `ALL_TESTS_PASSED` y no guarda datos.

## Requisitos

- **Android Studio** (con SDK de Android y Kotlin) o **JDK 17+** con Gradle Wrapper incluido.
- Dispositivo o emulador Android.

## Compilar desde el código

```bash
git clone https://github.com/Danix29/FocusApp.git
cd FocusApp
./gradlew testDebugUnitTest assembleDebug
```

El APK generado quedará en `app/build/outputs/apk/debug/app-debug.apk`.

## Instalar en un móvil

1. Descarga [`FocusLock.apk`](https://github.com/Danix29/FocusApp/releases/latest/download/FocusLock.apk) (o escanea el QR de **Compartir la app**) e instálalo.
2. Abre **FocusLock** y activa el **Servicio de Accesibilidad** cuando te lo pida.

## Actualizaciones

La app busca versiones nuevas al abrirse y dos veces al día, verifica el SHA-256 de la descarga y la instala. La primera vez Android pide permitir que FocusLock instale apps.

## Publicar una versión

Una sola vez, crea la clave de firma:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/setup-signing.ps1
```

Después, cada etiqueta `vX.Y.Z` publica la versión:

```bash
git tag v1.1.0 && git push origin v1.1.0
```

## Permisos y privacidad

| Permiso | Para qué |
|---|---|
| `BIND_ACCESSIBILITY_SERVICE` | Detectar la app abierta. No lee el contenido de la pantalla. Revocable desde Ajustes. |
| `INTERNET` | Buscar y descargar actualizaciones desde GitHub Releases. |
| `ACCESS_NETWORK_STATE` | Buscar actualizaciones solo cuando hay red. |
| `REQUEST_INSTALL_PACKAGES`, `UPDATE_PACKAGES_WITHOUT_USER_ACTION` | Instalar la actualización de la propia app. |
| `RECEIVE_BOOT_COMPLETED` | Mantener la búsqueda periódica tras reiniciar. |

Los datos de uso (`SharedPreferences` + SQLite) no salen del dispositivo.

## Limitaciones conocidas

- Es una herramienta de autodisciplina, no un control parental a prueba de manipulaciones: se puede desactivar desde Ajustes.
- Existe un instante mínimo entre la apertura de la app bloqueada y la aparición del overlay.
- Las versiones publicadas se firman con la clave del autor; una compilación local (`debug`) no puede actualizarse sobre ellas.

## Licencia

Distribuido bajo la licencia **[MIT](LICENSE)**.
