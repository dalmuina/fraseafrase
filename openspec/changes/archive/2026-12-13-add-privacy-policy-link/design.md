# Design

## Context

Motivo en `proposal.md`. Ajustes ya tiene una fila que sale de la pantalla: `PackStoreCard`, con el callback
`onOpenPackStore` que resuelve `:app` (`FraseAFraseApp.kt`). Las features no navegan ni conocen otras pantallas
(ADR-0010), y `release` elimina el permiso `INTERNET` del manifiesto.

## Goals / Non-Goals

**Goals:** cumplir el requisito con el patrón que ya existe y que la apertura se pueda probar sin navegador.

**Non-Goals:** un componente `Ds*` nuevo (solo lo usa una feature) y un puerto de dominio (no hay lógica).

## Decisions

### D1. La feature pide abrir; `:app` sabe qué y cómo

`SettingsRoute` y `SettingsScreen` reciben `onOpenPrivacyPolicy: () -> Unit = {}`, igual que `onOpenPackStore`. No pasa por
`SettingsAction` ni por el ViewModel: no cambia ningún estado. La fila se muestra siempre en `Loaded`, sin campo nuevo en
`SettingsUiState`. *Descartado:* URL en la feature; mezcla un dato de publicación con la pantalla.

### D2. `UriHandler` de Compose, no un `Intent` propio

En `:app`, fichero nuevo `ui/PrivacyPolicy.kt`:

- `internal const val PRIVACY_POLICY_URL`, con la URL de la spec.
- `internal fun UriHandler.openPrivacyPolicy()`, que llama a `openUri` y captura solo `IllegalArgumentException`.

`FraseAFraseApp` la invoca con `LocalUriHandler.current`. En la versión instalada (ui 1.13.1), `AndroidUriHandler` lanza
`ACTION_VIEW` y convierte `ActivityNotFoundException` en `IllegalArgumentException`. Al ser una interfaz sin tipos de
Android, se prueba en JVM con un fake. *Descartado:* `startActivity` directo; obliga a probarlo todo en un dispositivo.
*Descartado:* Custom Tabs; añade una librería sin necesidad.

La captura no es un error de dominio que haya que modelar: el único efecto es no hacer nada, igual que el audio sin voz.

### D3. Una fila privada común

`PackStoreCard` pasa a ser `NavigationRowCard(text, testTag, onClick)`, privada en `SettingsScreen.kt`, usada por las dos
filas. Tags: `settings-pack-store` (no cambia) y `settings-privacy-policy`. Mismos tokens; nada visual nuevo.

### D4. Textos

`settings_privacy_policy` en `feature/settings/src/main/res`:

| Carpeta | Texto |
|---|---|
| `values` | Privacy policy |
| `values-es` | Política de privacidad |
| `values-pt` | Política de privacidade |
| `values-fr` | Politique de confidentialité |
| `values-de` | Datenschutzerklärung |
| `values-it` | Informativa sulla privacy |
| `values-ru` | Политика конфиденциальности |

La página está en español e inglés, con enlaces para cambiar; todos los idiomas abren la misma URL.

### D5. Tests

| Escenario | Test |
|---|---|
| La fila aparece sin paquetes / es la última | `SettingsScreenTest` (instrumentado, `:feature:settings`) |
| Tocar la fila abre la política | `SettingsScreenTest` (callback), `PrivacyPolicyTest` (JVM, `:app`: URL exacta) y `PrivacyPolicyNavigationTest` (instrumentado, `:app`: cableado completo) |
| Ninguna app puede abrir la política | `PrivacyPolicyTest`: el fake lanza `IllegalArgumentException` y la función no la propaga |

`PrivacyPolicyNavigationTest` usa `Instrumentation.ActivityMonitor` con un `IntentFilter` para `ACTION_VIEW` y esa URL, en
modo bloqueante: cuenta la apertura sin abrir el navegador y no necesita `espresso-intents`.

## Risks / Trade-offs

- [La URL cambia o la web cae] → La URL vive en una constante y en `docs/release.md`, que avisa de mantener ambas y Play
  Console iguales. Las versiones ya instaladas seguirían abriendo la antigua: no se renombra el repo `fraseafrase-web`.
- [Sin navegador, la fila no da ninguna respuesta] → Caso muy raro; un mensaje exigiría estado y textos nuevos.
