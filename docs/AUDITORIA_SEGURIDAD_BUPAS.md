# Auditoría Técnica y de Seguridad — Aplicativo Móvil BUPAS

- **Proyecto:** BUPAS — Logística Reversiva de Baterías Usadas Plomo-Ácido
- **Paquete:** `co.com.coexito.bupas`
- **Stack:** Kotlin 2.2.10 · Jetpack Compose (Material 3) · Hilt · Room · DataStore · Retrofit/OkHttp
- **Repositorio:** `app-bupas` (rama `dev`)
- **Fecha del informe:** 23 de noviembre de 2026
- **Rol del auditor:** Arquitecto Mobile Senior / Auditor de Seguridad Android
- **Alcance:** estructura, arquitectura, diseño, seguridad, cumplimiento Google Play, buenas prácticas Kotlin, testing y release engineering
- **Tipo:** auditoría estática sobre código, configuración Gradle, manifiesto y artefactos. Incluye validación de compilación, tests unitarios y Android Lint.

---

## 1. Resumen ejecutivo

El aplicativo tiene una **base arquitectónica sólida** (Clean Architecture + MVVM/UDF, DI con Hilt, design system tokenizado), pero **no está apto aún para producción ni para Google Play** por hallazgos críticos de seguridad y de release engineering que no formaban parte del bloque de correcciones ejecutado en esta iteración.

En esta iteración se **resolvieron por completo** las observaciones **D1, D2, D3, D4 (diseño/accesibilidad/i18n) y A1–A5 (arquitectura y navegación)**.

### 1.1 Tabla de estado (antes → después)

| Dimensión | Antes | Después de esta iteración | Estado |
|---|---:|---:|---|
| Estructura y Arquitectura | 8.5 / 10 | **9.0 / 10** | Sólida |
| Diseño / Design System | 8.0 / 10 | **9.0 / 10** | Sólida |
| Internacionalización (i18n) | 2.0 / 10 | **8.0 / 10** | Buena (base `es-CO`) |
| Accesibilidad | 6.0 / 10 | **8.5 / 10** | Buena |
| Buenas prácticas Kotlin/Compose | 7.5 / 10 | **8.0 / 10** | Buena |
| Testing y calidad | 4.5 / 10 | **5.0 / 10** | Insuficiente |
| Seguridad de la aplicación | 3.5 / 10 | **3.5 / 10** | **Crítica (pendiente)** |
| Cumplimiento Google Play | 3.0 / 10 | **3.0 / 10** | **BLOQUEADO (pendiente)** |
| Release Engineering / CI-CD | 2.5 / 10 | **2.5 / 10** | **BLOQUEADO (pendiente)** |

### 1.2 Validación ejecutada

| Verificación | Comando | Resultado |
|---|---|---|
| Compilación Kotlin (devDebug) | `gradlew :app:compileDevDebugKotlin` | **BUILD SUCCESSFUL** |
| Tests unitarios | `gradlew :app:testDevDebugUnitTest` | **BUILD SUCCESSFUL** (13 tests) |
| Android Lint (devDebug) | `gradlew :app:lintDevDebug` | **BUILD SUCCESSFUL**, 0 errores, 38 warnings |

Los 38 warnings restantes son de naturaleza no bloqueante: 13 `GradleDependency`, 10 `NewerVersionAvailable`, 10 `PluralsCandidate`, 2 `AndroidGradlePluginVersion`, 1 `OldTargetApi`, 1 `ObsoleteSdkInt` y 1 `TypographyDashes`. **Se eliminaron las advertencias de `HardcodedText`, `UnusedResources`, `DefaultLocale`, `DataExtractionRules` y `ContentDescription`.**

---

## 2. Correcciones implementadas en esta iteración

### D1 — Fuente corporativa empaquetada (offline-first) ✅

**Problema:** Plus Jakarta Sans se resolvía con `ui-text-google-fonts`; en el primer arranque sin red no se garantizaba la tipografía corporativa (fallback del sistema).

**Solución:**
- Se descargó y empaquetó la fuente variable oficial en `app/src/main/res/font/plus_jakarta_sans_variable.ttf`.
- `core/designsystem/theme/Type.kt` ahora construye `PlusJakartaSansFontFamily` con `Font(resId, weight, variationSettings = FontVariation.Settings(FontVariation.weight(...)))` para pesos 400/500/600/700.
- Se eliminó la dependencia `androidx.compose.ui:ui-text-google-fonts` de `gradle/libs.versions.toml` y `app/build.gradle.kts`.
- Se eliminó `res/values/font_certs.xml` (ya no se requiere el proveedor de Google Fonts).

**Resultado:** identidad visual garantizada en primer arranque, sin red ni Google Play Services.

### D2 — Extracción de strings y español como idioma base ✅

**Problema:** `res/values/strings.xml` estaba vacío; el 100 % de los textos estaba embebido en Kotlin, impidiendo i18n, revisión de copy y localización.

**Solución:**
- Se creó un catálogo de **249 strings** en `app/src/main/res/values/strings.xml`, con placeholders tipados (`%1$s`, `%2$d`, etc.).
- Se migraron las pantallas y componentes reutilizables a `stringResource(...)`:
  - Auth: `LoginScreen`, `RecoverPasswordScreen`.
  - Órdenes: `OrdersInboxScreen`, `OrderDetailScreen`.
  - Recolección: `FieldCollectionScreen`, `FieldCollectionHeaderSections`, `FieldCollectionProvenientesSection`, `FieldCollectionSections`.
  - Acta: `ActaRespelScreen`, `ActaRespelDocumentSections`.
  - Design system: `BupasTopBar`, `BupasThemeSelector`, `BupasDialogs`, `BupasCards`, `BupasTextFields`, `BupasSignaturePad`, `BupasOrderFilterSheet`, `CoeBrandComponents`.
- `ThemeMode` pasó de etiquetas hardcodeadas a `@StringRes labelRes`.
- `AuthAlertModal` pasó de títulos hardcodeados a `@StringRes titleRes`.
- Idioma base: `res/xml/locales_config.xml` con `es-CO`, `android:localeConfig` en el manifiesto y `resourceConfigurations += listOf("es")` en Gradle.
- Formatos monetarios migrados de `Locale("es", "CO")` (constructor deprecado) a `Locale.forLanguageTag("es-CO")`.

**Resultado:** el idioma por defecto es español (Colombia) y los textos de UI son localizables vía recursos.

**Residual documentado:** los mensajes dinámicos generados en ViewModels (`completionAlertMessage`, `feedbackAlertMessage`, etc.) y las etiquetas de enums de dominio (`OrdenStatus.displayName`, `TipoBateriaProveniente.label`) permanecen en Kotlin. Se recomienda una evolución a `UiText`/`@StringRes` en una siguiente iteración. Lint reporta 10 `PluralsCandidate` (cantidades) pendientes de migrar a `<plurals>`.

### D3 — Tema XML moderno, SplashScreen API y barras del sistema ✅

**Problema:** tema XML legado `android:Theme.Material.Light.NoActionBar`, sin `SplashScreen` API ni tratamiento explícito de modo oscuro en el arranque.

**Solución:**
- Dependencia `androidx.core:core-splashscreen:1.0.1` añadida al catálogo y a `app/build.gradle.kts`.
- `res/values/themes.xml`:
  - `Theme.AppBupas` con `windowBackground`, barras transparentes y `windowLightStatusBar`/`windowLightNavigationBar`.
  - `Theme.AppBupas.Starting` con `parent="Theme.SplashScreen"`, icono, duración y `postSplashScreenTheme`.
- `res/values-night/themes.xml` y `res/values-night/colors.xml` para modo oscuro.
- `res/values/colors.xml` con fondos de ventana y splash.
- `MainActivity` invoca `installSplashScreen()` antes de `super.onCreate(savedInstanceState)` y mantiene `enableEdgeToEdge()`.
- Manifiesto: la `MainActivity` usa `@style/Theme.AppBupas.Starting`.
- Backup hardening: `android:dataExtractionRules="@xml/data_extraction_rules"` y `android:fullBackupContent="false"`; el XML excluye `root/file/database/sharedpref/external` en cloud backup y device transfer.

**Resultado:** arranque con splash nativo, respeto de dark mode y endurecimiento de backup.

### D4 — Accesibilidad y ergonomía táctil ✅

**Problema:** faltaban descripciones accesibles, `semantics`, `testTag` y verificación de tamaños táctiles.

**Solución:**
- `contentDescription` migradas a recursos (`cd_*`) y aplicadas a iconos significativos: volver, apariencia, salida segura, cerrar filtros, mostrar/ocultar contraseña, editar/eliminar proveniente, disminuir/aumentar Cantidad Acta, temas.
- Selector de tema: tamaño táctil corregido de **36.dp → 48.dp** y semántica `selected` añadida.
- Firma digital: `semantics { contentDescription = ... }` en el lienzo, reflejando estado (registrada / sin firma / invitar a firmar).
- Estados de carga de Detalle, Recolección y Acta: `contentDescription` de carga para lectores de pantalla.
- Botones primario/secundario/neutral/error/texto y stepper de cantidad: ya cumplían `minTouchTarget` (48.dp); se verificó.
- Iconos decorativos conservan `contentDescription = null` (práctica correcta).

**Resultado:** controles principales con descripción accesible y área táctil ≥ 48.dp.

### A1 — Guardián de sesión único y reutilizable ✅

**Problema:** la política de sesión estaba duplicada con cuatro `LaunchedEffect` en `BupasNavHost`.

**Solución:**
- Nuevo `core/navigation/SessionGuard.kt` con el composable `SessionGuard(sessionState, navController)`:
  - `Unauthenticated` + ruta no pública ⇒ Login limpiando el back stack.
  - `Authenticated` sobre Login ⇒ Bandeja de órdenes.
- `BupasDestination` expone `isPublic(route)` para Login y Recuperación.
- `BupasNavHost` invoca el guardián **una sola vez** y se eliminaron las guardias por pantalla.

### A2 — Limpieza robusta del back stack ✅

**Problema:** `popUpTo(navController.graph.id)` no garantizaba limpiar todo el historial.

**Solución:**
- Extensión `NavHostController.navigateClearingStack(route)` que usa `popUpTo(graph.findStartDestination().id) { inclusive = true }` + `launchSingleTop`.
- Aplicada en login exitoso y en la salida segura.

### A3 — Argumentos de navegación codificados ✅

**Problema:** interpolación directa de `numeroSolicitud` en rutas.

**Solución:**
- `BupasDestination.OrderDetail/FieldCollection/ActaCertificate.createRoute()` aplican `Uri.encode(numeroSolicitud)`.

### A4 — Precisión monetaria ✅

**Problema:** totales de compra agregados con `Double` (errores de redondeo).

**Solución:**
- Nuevo `domain/common/MoneyMath.kt` con `BigDecimal` y `RoundingMode.HALF_UP` a 2 decimales: `roundMoney`, `multiplyMoney`, `sumMoney`.
- `ArticuloBupas.valorCompraTotal`, `OrdenRecoleccion.valorCompraTotalEstimado` y `CalculateCollectionTotalsUseCase` usan la aritmética monetaria.

### A5 — Room sin migraciones destructivas ✅

**Problema:** `fallbackToDestructiveMigration()`, `exportSchema = false` y ausencia de esquemas versionados.

**Solución:**
- `BupasDatabase`: `exportSchema = true` y `MIGRATIONS: Array<Migration>` declarado.
- `OrderModule`: reemplazo de `fallbackToDestructiveMigration()` por `addMigrations(*BupasDatabase.MIGRATIONS)`.
- Configuración KSP `room.schemaLocation = "$projectDir/schemas"`.
- Esquema generado en `app/schemas/co.com.coexito.bupas.data.local.BupasDatabase/1.json`.

**Resultado:** base preparada para migraciones incrementales y sin pérdida silenciosa de borradores offline.

---

## 3. Hallazgos de seguridad que permanecen abiertos (bloqueantes)

> Estas observaciones **no** formaban parte del bloque D/A solicitado y **siguen vigentes**. Impiden publicar en Google Play y operar con datos reales.

| ID | Severidad | Hallazgo | Evidencia | Acción requerida |
|---|---|---|---|---|
| S1 | **Crítica** | Autenticación simulada embarcada: OTP fijo `123456` y credenciales en claro; `AuthModule` siempre enlaza `FakeAuthApiService` sin condicionar a entorno | `FakeAuthApiService.kt`, `core/di/AuthModule.kt` | Mover fakes a `debug/dev`; enlazar Retrofit real en `qa/prod`; rotar secretos; test de guardia |
| S2 | **Crítica** | Token de sesión en DataStore sin cifrar y **no enviado** en las peticiones (sin interceptor `Authorization`) | `SessionPreferencesDataSource.kt`, `core/di/NetworkModule.kt` | Token en Keystore/DataStore cifrado; interceptor auth + refresh; revalidación remota |
| S3 | Alta | Room sin cifrar con datos personales y firma Base64 | `BupasLocalDatabase.kt`, `FieldCollectionLocalDataSource.kt` | SQLCipher o cifrado de campos; retención local |
| S4 | Alta | R8/obfuscación deshabilitada en release | `app/build.gradle.kts` (`isMinifyEnabled = false`) | Habilitar `minifyEnabled` + `shrinkResources` + reglas |
| S5 | Alta | `targetSdk/compileSdk = 34` fuera de la política vigente de Play | `app/build.gradle.kts` | Subir a API 35/36 según requisito vigente y validar behavior changes |
| S6 | Alta | Sin `signingConfigs` de release ni evidencia de Play App Signing | `app/build.gradle.kts` | Keystore en secret manager + Play App Signing |
| S7 | Alta | Sin certificate pinning ni `networkSecurityConfig` | `app/src/main/res/xml/` | Pinning SPKI + `networkSecurityConfig` |
| S8 | Alta | Logging HTTP `BODY` en dev/qa puede exponer credenciales/OTP | `NetworkModule.kt` | `redactHeader`, nunca `BODY`; interceptor por buildType |
| S9 | Media | Fallback de entorno a DEV habilita logging si `BuildConfig` es inválido | `EnvironmentConfig.kt` | Fail-fast en producción |
| S10 | Media | `USE_FAKE_DATA=true` por defecto | `gradle.properties`, `app/build.gradle.kts` | Forzar `false` en `prod` + test |
| S11 | Alta | Sin `FLAG_SECURE` en pantallas con datos personales/firma | `MainActivity.kt` | `FLAG_SECURE` global o selectivo |
| S12 | Media | Sesión sin expiración/refresh | `AuthModels.kt`, `SessionPreferencesDataSource.kt` | `expiresAt` + refresh + revalidación |
| S13 | Media | Sin bloqueo anti-fuerza-bruta de OTP en cliente | `LoginViewModel.kt` | Backoff/intentos (defensa en profundidad) |
| S14 | Media | Credenciales/OTP en historial Git | `git log -p` | Rotar si fueron reales; evaluar limpieza de historial |
| S15 | Media | Sin Crashlytics/Play Integrity | — | Integrar observabilidad y Play Integrity |
| S16 | Media | Sin verificación de integridad/rooteo | — | Play Integrity (opcional según riesgo) |

### 3.1 Fortalezas de seguridad conservadas

- Permisos mínimos (`INTERNET`, `ACCESS_NETWORK_STATE`).
- `allowBackup="false"` + reglas de extracción de datos.
- Único componente exportado: `MainActivity` (LAUNCHER).
- Endpoints HTTPS; sin `usesCleartextTraffic`.
- `.env` ignorado y no versionado.
- Cierre de sesión con limpieza de back stack.
- Sin `Log.*`, `println`, `GlobalScope` ni `runBlocking` en producción.

---

## 4. Observaciones de arquitectura restantes (no bloqueantes)

| ID | Hallazgo | Recomendación |
|---|---|---|
| R1 | `FakeOrderApiService` (519 líneas) y `FakeAuthApiService` viven en `src/main` | Mover a source sets de desarrollo y excluir de `prod` |
| R2 | Totales de peso siguen en `Double` (kg) | Aceptable; si se requiere exactitud, usar enteros en gramos |
| R3 | `strings.xml` base español, pero faltan `values-en`/`<plurals>` | Añadir plurales y, si el negocio lo requiere, inglés |
| R4 | Mensajes dinámicos de ViewModel en Kotlin | Migrar a `UiText` con `@StringRes`/args |
| R5 | `mipmap-anydpi-v26` redundante con `minSdk 26` | Mover a `mipmap-anydpi` |
| R6 | Sin tests instrumentados ni Compose UI tests | Añadir `androidTest` para HU-001/005/006/007 |
| R7 | Sin CI/CD, SCA ni baseline profiles | Pipeline con lint + tests + SCA + AAB firmado |
| R8 | `versionCode` derivado de `git rev-list --count` | Usar contador monotónico de CI |

---

## 5. Checklist de salida a producción

1. ☐ **S1** Fakes fuera de `prod` y Retrofit real enlazado.
2. ☐ **S2** Interceptor `Authorization` + refresh; token cifrado.
3. ☐ **S5** `targetSdk/compileSdk` vigentes.
4. ☐ **S6** Firma de release + Play App Signing.
5. ☐ **S4** R8/obfuscación y `shrinkResources` habilitados.
6. ☐ **S3** Room cifrado o campos sensibles cifrados.
7. ☐ **S7/S8/S9/S10** Pinning, logging seguro y flags de entorno fail-fast.
8. ☐ **S11/S12/S13** `FLAG_SECURE`, expiración de sesión y anti-bruteforce.
9. ☐ Data Safety + política de privacidad (Ley 1581/2012 y Decreto 1377).
10. ☐ `.aab` productivo, Play Integrity/Crashlytics y CI con calidad/SCA.

---

## 6. Anexo — Archivos modificados/creados en esta iteración

**Nuevos**
- `app/src/main/res/font/plus_jakarta_sans_variable.ttf`
- `app/src/main/res/values/strings.xml` (249 strings)
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values-night/{colors,themes}.xml`
- `app/src/main/res/xml/locales_config.xml`
- `app/src/main/res/xml/data_extraction_rules.xml`
- `app/src/main/java/.../core/navigation/SessionGuard.kt`
- `app/src/main/java/.../domain/common/MoneyMath.kt`
- `app/schemas/.../BupasDatabase/1.json`

**Modificados (principales)**
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`
- `MainActivity.kt`
- `core/designsystem/theme/{Type,ThemeMode}.kt` y componentes reutilizables
- `core/navigation/{BupasDestination,BupasNavHost}.kt`
- `core/di/OrderModule.kt`, `data/local/BupasLocalDatabase.kt`
- `domain/model/BupasModels.kt`, `domain/usecase/CalculateCollectionTotalsUseCase.kt`
- Pantallas de `auth`, `orders`, `collection` y `certificate`

**Eliminados**
- `app/src/main/res/values/font_certs.xml`

---

## 7. Conclusión

Las observaciones **D1–D4 y A1–A5 quedaron resueltas y validadas** (compilación, 13 tests y lint sin errores). El aplicativo mejora de forma sustancial en diseño, accesibilidad, i18n, navegación segura, precisión monetaria y evolución de base de datos.

Sin embargo, el veredicto de publicación **sigue siendo NO APTO** hasta cerrar los hallazgos **S1, S2, S4, S5 y S6**, que son condiciones indispensables para Google Play y para el manejo de datos personales en producción.
