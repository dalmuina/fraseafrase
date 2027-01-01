# Design

## Context

Motivo en `proposal.md`. Ajustes ya tiene una fila que abre una página externa: la política de privacidad
(`add-privacy-policy-link`), con el callback en la feature y la URL y la apertura en `:app` (`ui/PrivacyPolicy.kt`).

## Goals / Non-Goals

**Goals:** cumplir el requisito con ese mismo patrón.

**Non-Goals:** componente `Ds*` nuevo, puerto de dominio (no hay lógica ni estado) y librería de reseñas de Google Play.

## Decisions

### D1. Misma división que la política de privacidad

`SettingsRoute`, `SettingsScreen` y `LoadedContent` reciben `onOpenAppRating: () -> Unit = {}`. La fila usa
`NavigationRowCard` con el tag `settings-rate-app`, entre `settings-how-it-works` y `settings-privacy-policy`. No pasa por
`SettingsAction` ni por el ViewModel: no cambia ningún estado.

### D2. Enlace `https` de la ficha, con el id de producción

En `:app`, fichero nuevo `ui/AppRating.kt`:

- `internal const val APP_RATING_URL`, con la URL de la spec.
- `internal fun UriHandler.openAppRating()`.

Google Play abre ese enlace en su app; sin ella, lo abre el navegador. El id es siempre el de producción: `debug` lleva el
sufijo `.debug` y no tiene ficha. *Descartado:* `market://`; falla sin Google Play y obligaría a un segundo intento.
*Descartado:* API de reseñas de Google Play; añade una librería y Google no la recomienda detrás de un botón, porque su
cuota puede hacer que no muestre nada.

### D3. Una sola captura de error

La captura de `IllegalArgumentException` de `openPrivacyPolicy()` se extrae a `internal fun UriHandler.openUriOrIgnore(uri:
String)`, en `ui/ExternalLinks.kt`, y la usan las dos funciones. `PrivacyPolicyTest` no cambia y cubre el refactor.

### D4. Textos

`settings_rate_app` en `feature/settings/src/main/res`:

| Carpeta | Texto |
|---|---|
| `values` | Rate the app |
| `values-es` | Valorar la app |
| `values-pt` | Avaliar a app |
| `values-fr` | Noter l’application |
| `values-de` | App bewerten |
| `values-it` | Valuta l’app |
| `values-ru` | Оценить приложение |

### D5. Tests

| Escenario | Test |
|---|---|
| Valorar la app aparece sin paquetes | `SettingsScreenTest` (instrumentado, `:feature:settings`) |
| Cómo funciona aparece sin paquetes / va debajo de la tienda | Los de `SettingsScreenTest`, que pasan a comparar con `settings-rate-app` |
| Tocar la fila abre la ficha | `SettingsScreenTest` (callback), `AppRatingTest` (JVM, `:app`: URL exacta) y `AppRatingNavigationTest` (instrumentado, `:app`: cableado, con `ActivityMonitor` bloqueante como `PrivacyPolicyNavigationTest`) |
| Ninguna app puede abrir la ficha | `AppRatingTest`: el fake lanza `IllegalArgumentException` y no se propaga |

El filtro de `AppRatingNavigationTest` usa esquema `https`, autoridad `play.google.com` y ruta `/store/apps/details`: un
`IntentFilter` no compara la consulta, así que el id exacto lo comprueba `AppRatingTest`.

## Risks / Trade-offs

- [Durante la prueba cerrada solo los testers ven la ficha] → Se comporta igual que en producción una vez publicada.
