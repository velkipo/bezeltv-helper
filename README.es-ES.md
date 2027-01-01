<p align="center">
  <img src="fastlane/metadata/android/en-US/images/tvBanner.png" alt="BezelTV Helper" width="460" />
</p>

# BezelTV Helper

[English](README.md) · [Español](README.es-ES.md)

Puente de accesibilidad compañero para [**BezelTV**](https://bezeltv.app/), desarrollado **100 % desde cero** en Kotlin + Jetpack Compose para TV + Material 3 Expressive UI bajo licencia **GNU GPLv3** (`minSdk = 24`, `targetSdk = 35`).

- **Página oficial del Helper:** [bezeltv.app/helper](https://bezeltv.app/helper)
- **Web oficial de BezelTV:** [bezeltv.app](https://bezeltv.app/)
- **Galería de arte y packs:** [gallery.bezeltv.app](https://gallery.bezeltv.app/)
- **Incidencias y sugerencias:** [bezeltv.app/report](https://bezeltv.app/report)
- **Privacidad:** [bezeltv.app/privacy](https://bezeltv.app/privacy)
- **Licencia:** [GNU GPLv3](LICENSE) · [bezeltv.app/license](https://bezeltv.app/license) (`GPL-3.0-or-later`)
- **Estudio:** [velkipo_](https://velkipo.dev/) · [Contacto](https://velkipo.dev/contact)

---

## Compatibilidad de plataformas

- **Android TV y Google TV:** Android 7.0+ (`API 24+`).
- **Amazon Fire TV (solo Fire OS basado en Android):** Compatible únicamente con dispositivos Fire TV que ejecutan **Fire OS 6+ basado en Android**. **No compatible con Amazon Vega OS** (el nuevo sistema propio basado en Linux sin Android de Amazon).

---

## ¿Por qué `BezelTV Helper` es una aplicación independiente?

**BezelTV** está diseñado intencionadamente como un launcher con **cero permisos** (`0` `<uses-permission>` en `AndroidManifest.xml`). Separar los servicios de accesibilidad y ajustes avanzados en esta aplicación opcional responde a dos motivos:

1. **Mínimos privilegios y privacidad:** Quien solo busque un launcher minimalista no necesita conceder `AccessibilityService` ni `WRITE_SECURE_SETTINGS`. Únicamente quien desee remapear botones del mando o sustituir Inicio en Fire OS instala este complemento.
2. **Compatibilidad con tiendas oficiales:** Google Play y Amazon Appstore restringen el uso de `AccessibilityService` y la interceptación del launcher de fábrica. Aislar esas funciones en **BezelTV Helper** permite que **BezelTV** cumpla las políticas de todas las tiendas oficiales mientras **BezelTV Helper** se distribuye libremente por canales FOSS.

> **BezelTV Helper es un complemento opcional y no sustituye a BezelTV.** Si activas su servicio de accesibilidad, solo ve las pulsaciones del mando o las reglas que tú configures. No lee contraseñas, lo que aparece en pantalla ni datos personales, y puedes desactivarlo cuando quieras desde los ajustes del sistema.

### Qué añade a BezelTV

- Remapeo de botones físicos del mando (`keyCode` / `scanCode`, pulsación corta/larga, captura interactiva y asistente de reglas paso a paso).
- Reglas por ventana e interceptación de Inicio en **Fire OS basado en Android** con velo OLED `#0E0F12`.
- Opciones de compatibilidad (evitar doble salto de volumen, envío directo de botones para mandos de juego, volver a Inicio al encender, sincronización BLE Power en Fire TV, botón Aplicaciones hacia la Bóveda de BezelTV) y autorreparación opcional vía ADB (`WRITE_SECURE_SETTINGS`).
- Comunicación IPC pasiva verificada por huella **SHA-256** mutua para desbloquear su configuración dentro de BezelTV solo cuando el Helper oficial está instalado y mostrar avisos offline de actualización sin acceso a internet.

---

## Capturas

<details>
<summary>Ver capturas en TV (1080p)</summary>

| Resumen | Comportamiento y compatibilidad |
|---|---|
| ![Resumen](fastlane/metadata/android/es-ES/images/tvScreenshots/1.png) | ![Comportamiento](fastlane/metadata/android/es-ES/images/tvScreenshots/2.png) |
| **Reglas de botones y pantallas** | **Asistente paso a paso** |
| ![Reglas](fastlane/metadata/android/es-ES/images/tvScreenshots/3.png) | ![Asistente](fastlane/metadata/android/es-ES/images/tvScreenshots/4.png) |
| **Entradas físicas de TV** | **ADB y Sistema** |
| ![Entradas TV](fastlane/metadata/android/es-ES/images/tvScreenshots/5.png) | ![ADB y Sistema](fastlane/metadata/android/es-ES/images/tvScreenshots/6.png) |

</details>

---

## Privacidad, seguridad y canales de distribución

- Cero permiso `android.permission.INTERNET` — funcionamiento 100 % offline ([Política de privacidad](https://bezeltv.app/privacy)).
- Cero telemetría, analíticas, publicidad o SDKs propietarios (preparado para F-Droid y compilaciones reproducibles).
- **Canales de descarga y actualización** *(fuera de Google Play y Amazon Appstore)*:
  - [Página oficial del Helper](https://bezeltv.app/helper) · [GitHub Releases](https://github.com/velkipo/bezeltv-helper/releases) · **Código Downloader:** `7133578` · **F-Droid** *(en revisión)*.
- **Huella `SHA-256` del certificado oficial de firma:**
  ```text
  A4:63:45:20:C5:78:01:72:E1:2C:2F:7E:F4:34:2C:54:45:1D:C1:F3:9E:9B:04:DC:19:65:37:E1:D2:9E:8B:AE
  ```
- **Verificar descargas de GitHub:** Cada versión incluye su archivo de suma de verificación `.apk.sha256` (`sha256sum -c bezeltv-helper-*.apk.sha256`).

---

## Guía paso a paso: autorreparación ADB y activación en Fire OS

En **Android TV / Google TV**, conceder el permiso ADB es **opcional** (sirve para que Helper reactive automáticamente la accesibilidad si tu televisor la desactiva tras un reinicio). En **Fire OS basado en Android**, Amazon oculta el interruptor de accesibilidad en los ajustes del sistema, por lo que estos dos comandos son necesarios para activar el servicio la primera vez *(nota: los Fire TV con **Vega OS** no ejecutan aplicaciones Android ni servicios de accesibilidad ADB)*.

Dentro de la propia app (**ADB y Sistema → Autorreparación ADB**) tienes botones para copiar cualquiera de las dos variantes al portapapeles. Aquí tienes también los comandos listos para copiar:

### Comandos para copiar

**Con prefijo `adb shell`** *(para usar desde ordenador o desde Termux con `android-tools`)*:

```bash
adb shell pm grant dev.velkipo.bezeltv.helper android.permission.WRITE_SECURE_SETTINGS
adb shell settings put secure enabled_accessibility_services dev.velkipo.bezeltv.helper/.service.BezelAccessibilityService
```

**Sin prefijo `adb shell`** *(para pegar dentro de apps que ya abren una consola dentro de ADB, como LADB o aShell)*:

```bash
pm grant dev.velkipo.bezeltv.helper android.permission.WRITE_SECURE_SETTINGS
settings put secure enabled_accessibility_services dev.velkipo.bezeltv.helper/.service.BezelAccessibilityService
```

---

### Opción 1 — Directamente en el televisor (sin ordenador)

Una app de terminal normal sin permisos elevados no puede conceder permisos por sí sola; hace falta activar la **depuración ADB** y usar un cliente ADB local de software libre (sin anuncios ni rastreadores):

- **Recomendación ética (100 % FOSS):**
  - **[aShell](https://github.com/sunilpaulmathew/ashell)** (*GNU GPLv3*, disponible en F-Droid / GitHub) junto con **[Shizuku](https://github.com/RikkaApps/Shizuku)** (*Apache-2.0*), o **[LADB](https://github.com/tytydraco/LADB)** (*GNU GPLv3*, código abierto en GitHub), o **[Termux](https://github.com/termux/termux-app)** (*GNU GPLv3*, en F-Droid / GitHub) + paquete `android-tools`.

**Pasos en Android TV 11+ / Google TV (con aShell + Shizuku o LADB):**
1. Ve a **Ajustes del sistema → Sistema → Información** y pulsa **7 veces** sobre *Compilación de SO de Android TV* para activar las **Opciones para desarrolladores**.
2. Entra en **Opciones para desarrolladores** y activa **Depuración inalámbrica** (o **Depuración ADB**).
3. En *Depuración inalámbrica*, entra en **Emparejar dispositivo con código de emparejamiento** y anota el puerto y el código de 6 dígitos (en pantalla dividida o anotándolos para introducirlos en Shizuku o LADB).
4. En **aShell** (con Shizuku activo) o en **LADB**, abre la consola y pega el bloque **sin `adb shell`** (o cópialo directamente desde *BezelTV Helper → ADB y Sistema → Copiar sin «adb shell»*).
5. Vuelve a **BezelTV Helper**: verás indicados los estados **Accesibilidad activa** y **Autorreparación ADB lista**.

*(Si prefieres usar **Termux** en la TV o en Fire TV con depuración en red: ejecuta `pkg install android-tools`, conecta con `adb connect <IP_DEL_TV>:5555` o `adb pair`, acepta el aviso en la tele y pega los comandos **con `adb shell`**.)*

---

### Opción 2 — Desde otro móvil Android (sin ordenador)

1. Activa **Opciones para desarrolladores → Depuración ADB / USB** en el televisor o Fire TV (en Fire TV: *Ajustes → Mi Fire TV → Acerca de → pulsa 7 veces sobre el nombre del dispositivo → Opciones para desarrolladores → Depuración ADB*).
2. En tu móvil, instala **[Termux](https://github.com/termux/termux-app)** desde F-Droid o GitHub y ejecuta:
   ```bash
   pkg update && pkg install android-tools
   adb connect <IP_DEL_TV>:5555
   ```
3. Acepta en la pantalla del televisor la ventana **"¿Permitir depuración USB?"** (marca *"Permitir siempre desde este ordenador"*).
4. Pega los comandos **con `adb shell`** mostrados arriba.

---

### Opción 3 — Desde ordenador (Windows, macOS o Linux)

1. Activa **Depuración ADB** en el televisor o Fire TV (como en el paso 1 de la Opción 2) y anota su dirección IP local en *Ajustes → Red*.
2. Descarga las herramientas oficiales **[Android SDK Platform Tools (`adb`)](https://developer.android.com/tools/releases/platform-tools)** (o instálalas desde el gestor de paquetes de tu sistema: `brew install android-platform-tools` en macOS, `sudo apt install adb` en Debian/Ubuntu).
3. En una terminal, conéctate al televisor (por Wi-Fi o USB):
   ```bash
   adb connect <IP_DEL_TV>:5555
   ```
4. Acepta el diálogo **"¿Permitir depuración USB?"** en la pantalla del televisor.
5. Copia desde Helper (*Copiar con «adb shell»*) o desde esta guía el bloque **con prefijo `adb shell`** y ejecútalo en la terminal.

---

## Traducciones y contribuciones

[![Estado de la traducción](https://hosted.weblate.org/widget/bezeltv/helper-app/svg-badge.svg)](https://hosted.weblate.org/engage/bezeltv/)

- BezelTV Helper usa `res/values/strings.xml` (`en`) como idioma base e incluye español de España (`res/values-es-rES/strings.xml`) (`generateLocaleConfig = true`).
- **Traduce en Hosted Weblate:** [hosted.weblate.org/projects/bezeltv](https://hosted.weblate.org/projects/bezeltv/) ([componente Helper App](https://hosted.weblate.org/projects/bezeltv/helper-app/))
- **Norma de traducción:** Al traducir, mantén una redacción neutra e inclusiva sin asumir el género de quien usa la aplicación.
- **Incidencias y sugerencias:** Puedes enviarnos fallos, mejoras o registros de diagnóstico (con la opción de **ocultar datos personales** si lo prefieres) desde el [formulario de incidencias](https://bezeltv.app/report) o abriendo una incidencia en GitHub.

---

## Compilación

```bash
./gradlew testReleaseUnitTest lintVitalRelease assembleRelease
```

---

## Android abierto y estándares europeos voluntarios

- **Keep Android Open:** Apoyamos [Keep Android Open](https://keepandroidopen.org/) — las personas deben conservar la libertad de instalar software de código abierto directamente en los dispositivos que poseen sin restricciones obligatorias.
- **Estándares europeos (alineación voluntaria FOSS):** Aunque como software libre no comercial esté exento, `velkipo_` alinea voluntariamente BezelTV Helper con las prácticas de seguridad de la **Ley de Ciberresiliencia Europea (CRA)**, accesibilidad **UNE-EN 301 549 / EAA** y distribución abierta (**DMA** y compilaciones reproducibles en **F-Droid**).

---

## Enlaces

- [Web de BezelTV](https://bezeltv.app/) · [Página del Helper](https://bezeltv.app/helper) · [Galería](https://gallery.bezeltv.app/) · [Privacidad](PRIVACY.md) · [Lista de cambios](CHANGELOG.md) · [Incidencias](https://bezeltv.app/report) · [Licencia](https://bezeltv.app/license)

---

*En caso de discrepancia entre traducciones, prevalece la versión en inglés (`README.md`).*
