# Plan de alineación con AGENT-MOBILE.md

## Objetivo

Alinear la estructura y las reglas de implementación del proyecto con `AGENT-MOBILE.md` sin cambiar ni degradar el flujo MVVM actual.

El plan incorpora además las reglas móviles aplicables de `AGENT-SECURITY.md`: protección de secretos, almacenamiento seguro, red autenticada, trazabilidad de riesgos, revisión obligatoria antes de commits y prohibiciones sobre acciones destructivas o de publicación.

El resultado esperado conserva:

- MVVM con Compose, Hilt, Coroutines y `StateFlow`.
- La separación `presentation -> domain <- data`.
- La funcionalidad de autenticación existente.
- `AppResult` sellado y manejo exhaustivo de errores.
- El cifrado obligatorio de la contraseña antes de enviarla.

## Avance de implementación

- **Fase 0 — Línea base e inventario:** se confirmó `:app`, se inventariaron las features y modelos compartidos y se preservó el árbol local existente sin leer ni imprimir configuración sensible. La revisión estática de dependencias y controles de seguridad pasó.
- **Fase 1 — Límites:** las features se mantienen como paquetes Kotlin dentro de `:app`; los modelos compartidos usados por varios flujos están en `domain/shared`.
- **Fases 2–7 — Features y shell:** autenticación, órdenes, creación de órdenes, recolección, certificado, sincronización, dashboard y perfil están reubicados bajo `feature/<nombre>/{data,domain,presentation}` cuando aplica. Navegación y shell están en `app/navigation` y `app/shell`; conectividad y base de datos común permanecen en `core`.
- **Fase 8 — DI:** los bindings de negocio se distribuyeron en módulos Hilt por feature; `core/di` conserva red, dispatchers, conectividad, base de datos y utilidades globales.
- Los contratos de órdenes, recolección y acta están separados por feature. `OrderWorkflowRepositoryImpl` conserva el acceso compartido al agregado de órdenes/cache/outbox; el composition root lo enlaza con esos contratos desde `app/di`, sin que una feature importe el `data` de otra.
- **Validación actual:** `.\gradlew.bat testDebugUnitTest assembleDebug` y `.\gradlew.bat assembleRelease` pasaron después de mover features, separar contratos y redistribuir DI. No se ejecutó smoke test en dispositivo/emulador.
- **Fase 9 — Modularización Gradle:** se conserva un solo módulo `:app`; no hay evidencia de beneficio suficiente para extraer módulos Gradle en esta etapa.
- **Pendiente:** ejecutar smoke test manual en dispositivo/emulador; no se dispone de una ejecución física/emulada en esta validación.

## Estado actual verificable

### Ya alineado

- El proyecto usa Kotlin, Jetpack Compose, Material 3, Hilt, Retrofit, OkHttp, kotlinx.serialization y Gradle Kotlin DSL.
- La aplicación está en el módulo Gradle único `:app`; los flujos de negocio están organizados en `feature/<feature>/{data,domain,presentation}`.
- `core/di` contiene bindings transversales; cada feature con bindings propios tiene su módulo Hilt dentro de `feature/<feature>/di`.
- La navegación raíz y el shell están bajo `app/navigation` y `app/shell`; dashboard y preferencias pertenecen a sus features.
- `BupasUserRole`, `UserSession`, `OrdenRecoleccion`, `OrdenStatus` y otros contratos realmente compartidos están en `domain/shared`.
- `LoginViewModel` expone `StateFlow<LoginUiState>` y usa `viewModelScope`.
- `LoginRoute` obtiene el ViewModel y `LoginScreen` recibe estado y acciones.
- `safeApiCall` usa un `AppResult` sellado y conserva `CancellationException`.
- Los dispatchers son inyectables y se usan en el repositorio.
- Las pruebas cubren cifrado, `safeApiCall`, ViewModels y flujos de sincronización/órdenes/recolección/acta.
- Las dependencias están centralizadas en `libs.versions.toml`.

### Controles revalidados

| Control | Estado observado |
|---|---|
| Sesión | `SecureSessionStorage` cifra con AES/GCM y Android Keystore; `allowBackup` está deshabilitado. |
| Respuestas HTTP | 401 invalida el token y limpia sesión; 403 devuelve respuesta genérica de acceso denegado. |
| Logging | El logging HTTP está en nivel `NONE` y redacciona `Authorization` y `SSO-Access-Token`. |
| Previews de login | No precargan credenciales; el preview de 2FA solo usa email enmascarado y código fijo de prueba. |
| Configuración local | `local.properties` está ignorado y no está versionado. Gradle lee `BUPAS_API_URL` y `BUPAS_RSA_PUBLIC_KEY`; `EnvironmentConfig` solo contiene una URL local de emulador como fallback. No se leyeron ni imprimieron valores locales. |
| CI/CD | `android-build.yml` asigna variables `*_DEV`, `*_TEST` y `*_PRD` para branches `dev`, `test` y `main`; configura Java 25, corre tests y arma/sube el APK sin imprimir esos valores. |
| Dominio | Los modelos y casos de uso no importan AndroidX/Compose, Retrofit, OkHttp, DTOs ni `NetworkError`. |

No se ejecutó el flujo remoto de GitHub Actions ni se inspeccionaron valores de variables/secretos. No abrir ni copiar archivos locales de secretos; registrar únicamente nombres de propiedades y el estado del control.

## Arquitectura objetivo

Organizar el código por funcionalidad bajo `feature/<feature>` y mantener las capas dentro de cada feature. El namespace Android correcto es `co.com.coexito.bupas`.

La primera etapa es **organización de paquetes dentro del módulo existente `:app`**. Un paquete `feature/auth` no es por sí mismo un módulo Gradle. Actualmente `settings.gradle.kts` incluye únicamente `:app`; no se deben crear módulos Gradle hasta que la feature tenga límites y dependencias estables.

```text
app/src/main/java/co/com/coexito/bupas/
├── BupasApplication.kt
├── MainActivity.kt
├── core/
│   ├── common/
│   ├── config/
│   ├── designsystem/
│   ├── di/                         # DI global: red, dispatchers, seguridad compartida
│   ├── navigation/                 # Helpers y protección reutilizable
│   ├── network/
│   └── security/
├── domain/
│   └── shared/                     # Solo contratos/modelos realmente compartidos
└── feature/
    ├── auth/                       # HU-001: credenciales, 2FA, recuperación y sesión
    │   ├── data/
    │   │   ├── local/
    │   │   ├── remote/
    │   │   ├── mapper/
    │   │   └── repository/
    │   ├── domain/
    │   │   ├── model/
    │   │   ├── repository/
    │   │   └── usecase/
    │   ├── presentation/
    │   │   ├── login/
    │   │   ├── twofactor/
    │   │   ├── recovery/
    │   │   └── session/
    │   ├── navigation/
    │   └── di/
    ├── orders/                     # HU-005: bandeja asignada, filtros y detalle
    │   ├── data/
    │   ├── domain/
    │   ├── presentation/
    │   ├── navigation/             # Si la feature expone destinos propios
    │   └── di/                     # Si requiere bindings propios
    ├── collection/                 # HU-006: captura, provenientes y cierre
    │   ├── data/
    │   ├── domain/
    │   ├── presentation/
    │   ├── navigation/
    │   └── di/
    ├── certificate/                # HU-007: generación y consulta del Acta Respel
    │   ├── data/
    │   ├── domain/
    │   ├── presentation/
    │   ├── navigation/
    │   └── di/
    ├── ordercreation/              # Asistente de creación de órdenes existente
    ├── sync/                       # Sincronización, cola offline y reintentos
    ├── dashboard/                  # Inicio y resumen operativo
    └── profile/                    # Perfil y preferencias del usuario
```

Las carpetas `data`, `domain`, `presentation`, `navigation` y `di` se crean solo cuando la feature realmente las necesita; no se deben agregar paquetes vacíos. Los modelos y contratos pertenecen al `domain` de la feature que los posee. Solo los modelos usados por varias features van en `domain/shared`; no duplicar modelos para evitar definir su propietario.

### Reglas para DI y módulos Gradle

- `feature/<feature>/di` contiene bindings Hilt propios de esa feature. El módulo global `core/di` queda para infraestructura transversal; no debe concentrar bindings de todos los repositorios.
- La feature declara sus destinos en `feature/<feature>/navigation`; el `NavHost` raíz solo compone y conecta las rutas. ViewModels no reciben `NavController`.
- En la etapa actual, estas rutas son **paquetes Kotlin dentro de `:app`**, no proyectos Gradle separados.
- Si una feature amerita aislamiento de compilación o propiedad de equipo, se convierte en `:feature:<nombre>` con su propio `feature/<nombre>/build.gradle.kts` y se registra en `settings.gradle.kts`. El wiring de la app queda en `:app`.
- No crear módulos Gradle separados `data`, `domain` y `presentation` por defecto. Si más adelante se necesita aislamiento estricto por capa, usar `:feature:<nombre>:domain`, `:feature:<nombre>:data` y `:feature:<nombre>:presentation`, respetando `data -> domain`, `presentation -> domain` y evitando ciclos. Los bindings DI se ubican junto a la implementación que enlazan o en el composition root de la feature.

La migración debe mantener `LoginUiState.kt`, `LoginRoute.kt` y `LoginScreen.kt` separados; no mezclar el ViewModel con el composable.

## Plan de implementación y refactorización

La refactorización se ejecuta en paquetes dentro de `:app` y feature por feature. No hacer una reorganización masiva ni crear módulos Gradle durante los primeros movimientos.

### Fase 0 — Revalidar la línea base e inventariar propiedad

1. Confirmar `git status`, módulo Gradle activo y configuración de ambientes sin imprimir valores locales.
2. Ejecutar `.\gradlew.bat testDebugUnitTest` y `.\gradlew.bat assembleDebug`; registrar qué tareas pasan y los fallos existentes.
3. Inventariar clases actuales por capa: `presentation`, `domain`, `data`, `core`, navegación, DI y pruebas.
4. Crear una matriz de propiedad: cada DTO, modelo, repository, use case, ViewModel, pantalla y prueba se asigna a una sola feature.
5. Identificar modelos realmente compartidos (`OrdenRecoleccion`, artículos, sesión, etc.). Acordar su dueño o moverlos a `domain/shared` solo si varias features los necesitan.
6. Revalidar los hallazgos del diagnóstico anterior; retirar del plan los que ya no apliquen y registrar riesgos vigentes.

**Criterio de salida:** línea base reproducible, inventario completo y sin movimiento de archivos todavía.

### Fase 1 — Fijar límites de arquitectura y dependencias

1. Adoptar el namespace `co.com.coexito.bupas.feature.<feature>.<layer>`.
2. Mantener en `core` únicamente infraestructura reutilizable: configuración, red, seguridad, diseño visual, dispatchers y navegación compartida.
3. Mantener contratos y modelos propios dentro del `domain` de su feature; `data` implementa esos contratos; `presentation` depende de `domain`.
4. Prohibir imports entre capas en dirección inversa: `domain` no importa `data`, Android, Retrofit, OkHttp ni DTOs.
5. Prohibir dependencias de una feature hacia la `presentation` o `data` de otra feature. Integrar destinos desde `:app`; compartir únicamente contratos/modelos de dominio aprobados.
6. Crear `navigation/` y `di/` solo en features que los necesiten. No agregar carpetas vacías.

**Criterio de salida:** catálogo de features y grafo de dependencias acordados antes de migrar código.

### Fase 2 — Migrar `auth` como feature piloto

1. Reubicar autenticación, 2FA, recuperación y sesión en `feature/auth/{data,domain,presentation}`.
2. Mover DTO mappers y `AuthRepositoryImpl` a `feature/auth/data`; conservar contratos de repositorio y casos de uso en `feature/auth/domain`.
3. Mantener Route, Screen, UI State/Events y ViewModel en `feature/auth/presentation`.
4. Colocar destinos y DI propios en `feature/auth/navigation` y `feature/auth/di`; dejar red, dispatchers y seguridad comunes en `core`.
5. Quitar dependencias de transporte de errores/modelos de dominio y mapear errores en los límites de `data`/`presentation`.
6. Preservar el cifrado RSA, el valor original de la contraseña, los efectos y la navegación existentes.
7. Actualizar imports, bindings Hilt y pruebas en el mismo movimiento lógico.

**Pruebas/gate:** pruebas de mapper, repositorio, use cases y ViewModel de auth; `testDebugUnitTest`; compilar e instalar `debug`; validar login/2FA/recovery con servicios fake o MockWebServer, nunca contra el backend real.

### Fase 3 — Separar `orders` de `ordercreation`

1. Mover inbox, consulta, filtros de fecha y detalle a `feature/orders`.
2. Extraer `CreateOrderWizard*`, sus contratos/ViewModel, use cases, DTOs y repositorio de creación a `feature/ordercreation`.
3. Separar APIs y mappers de lectura de órdenes de los de creación; no dejar un `OrdersRepositoryImpl` con responsabilidades de ambos flujos.
4. Ubicar navegación y bindings por feature; la integración entre ambas la realiza el grafo raíz de `:app`.
5. Acordar propiedad de los modelos que también usa `collection`, y compartir solo los que sean verdaderamente transversales.

**Pruebas/gate:** inbox, filtros, consulta, detalle, validaciones de creación y catálogo offline; ejecutar pruebas de las dos features y `testDebugUnitTest`.

### Fase 4 — Migrar `collection`

1. Mover flujo de captura, cantidades, provenientes, responsable, cierre y modo solo lectura a `feature/collection`.
2. Reubicar sus use cases y contratos de repositorio en `domain`; repositorios, almacenamiento local y mappers en `data`.
3. Mantener `CalculateCollectionTotalsUseCase` en el dominio de colección.
4. Evitar que `collection` importe pantallas, ViewModels o repositorios concretos de `orders`; usar contratos/modelos compartidos aprobados.
5. Mantener las reglas offline y de cierre como casos testeables, no como lógica dentro de Compose.

**Pruebas/gate:** recálculo de cantidades/peso/valor, validación, persistencia, sincronización pendiente, cierre y read-only; `testDebugUnitTest` y compilación.

### Fase 5 — Migrar `certificate` (Acta Respel)

1. Mover consulta, visualización PDF, generación y reintentos a `feature/certificate`.
2. Mantener la generación automática disparada por el caso de uso de cierre de recolección cuando la cantidad total sea mayor a cero.
3. Definir un contrato de dominio para solicitar/consultar el acta sin crear dependencia circular entre `certificate` y `collection`.
4. Compartir los identificadores y modelos del acta por un contrato estable; no compartir DTOs.

**Pruebas/gate:** generación condicional, códigos INS/POS, consulta y reintentos; pruebas del contrato entre cierre y certificado.

### Fase 6 — Delimitar `sync` y capacidades offline

1. Separar la UI de sincronización, casos de uso, estado observable, cola y handlers bajo `feature/sync`.
2. Distinguir coordinación de sincronización (feature) de infraestructura común como conectividad, base local y dispatchers (`core`).
3. Hacer que orders, ordercreation y collection expongan operaciones de sincronización mediante contratos; `sync` no debe depender de sus implementaciones `data`.
4. Definir propiedad, retención y consistencia de outbox/drafts para no duplicar escrituras locales.
5. Mantener reintentos idempotentes y resultados de cada recurso observables por la UI.

**Pruebas/gate:** carga inicial, reintentos, concurrencia, errores por recurso, cola offline y replay; tests con repositorios fake/Room in-memory donde aplique.

### Fase 7 — Separar shell, dashboard y perfil

1. Mantener `MainActivity` mínimo: tema, ViewModels de aplicación y montaje del grafo raíz.
2. Mover `BupasNavHost` y la composición de destinos a la capa de aplicación; `core/navigation` conserva solo utilidades comunes.
3. Separar dashboard de shell (`feature/dashboard/presentation` vs. navegación raíz).
4. Extraer perfil y preferencias de `MainShellScreen` a `feature/profile`.
5. Mantener connectivity banner y etiqueta de ambiente como capacidades globales de `core`; no crearles feature de negocio.
6. Los destinos de cada feature se registran desde sus propios `navigation/`; no pasar `NavController` a ViewModels.

**Pruebas/gate:** navegación login → app, back stack seguro, tabs, enlaces a detalle/colección/acta, logout y ambiente visible en todas las rutas.

### Fase 8 — Consolidar DI y composición

1. Mover cada binding de repositorio/servicio a `feature/<feature>/di`; las implementaciones compartidas por más de una feature se enlazan desde `app/di`.
2. Mantener `core/di` para infraestructura global; evitar un único módulo central con bindings de negocio de todas las features.
3. El composition root (`:app`) incluye navegación y dependencias de features; solo conoce las implementaciones compartidas que debe enlazar a contratos de dominio.
4. Revisar ciclos Hilt y dependencias Gradle tras cada feature, no al final.

**Criterio de salida:** cada feature puede explicar sus bindings, rutas y APIs públicas; `:app` compone y enlaza únicamente adaptadores compartidos entre features.

### Fase 9 — Decidir modularización Gradle

1. Primero terminar y estabilizar los límites de paquetes en `:app`.
2. Evaluar por feature tamaño, tiempo de compilación, ownership de equipo y dependencias; no convertir automáticamente cada carpeta en módulo.
3. Si hay beneficio, extraer una feature completa como `:feature:<nombre>` con `build.gradle.kts` propio; declararla en `settings.gradle.kts`.
4. Mantener `data`, `domain` y `presentation` como paquetes dentro de esa feature al inicio. Solo separar `:feature:<nombre>:domain`, `:data` y `:presentation` si existe una necesidad demostrable de aislamiento.
5. Mantener dependencias acíclicas: `data -> domain`, `presentation -> domain`, `:app -> features`; el dominio no depende de Android/data.
6. Hacer la primera extracción piloto con `auth`, medir compilación y verificar Hilt antes de repetir con otras features.

**Criterio de salida:** decisión documentada (seguir en `:app` o extraer módulos) con pruebas de build por cada variante afectada.

### Fase 10 — Calidad, seguridad y entrega por feature

1. Para cada migración, ejecutar primero pruebas del feature; después `testDebugUnitTest`, `assembleDebug` y smoke test.
2. Mantener MockWebServer/fakes; nunca usar endpoints reales en pruebas automatizadas.
3. Revalidar seguridad: almacenamiento de sesión, token, 401/403, redacción de logs, HTTPS, configuración de URLs/clave pública y ausencia de clave privada.
4. Verificar previews y componentes stateless; mantener archivos acotados y responsabilidades únicas.
5. Revisar diff e imports obsoletos; eliminar clases duplicadas únicamente cuando no queden consumidores.
6. Actualizar el catálogo de features y riesgos al completar cada etapa; no introducir dependencias nuevas sin la confirmación requerida por el proyecto.

**Criterio de salida:** todas las features migradas compilan y prueban, no hay referencias cruzadas a capas internas y el APK se construye en el pipeline.

### Estrategia de cambios revisables

- Un PR por feature o por extracción de módulo; no mezclar reubicaciones masivas con cambios funcionales o de seguridad.
- Dentro de cada feature, migrar en orden: `domain` → `data` → `presentation` → `navigation/di` → wiring en `:app` → pruebas.
- Conservar comportamiento y contratos públicos durante el traslado; no renombrar APIs solo por estética.
- Después de cada etapa, buscar imports a la ruta anterior y compilar antes de iniciar la siguiente.
- Si una feature falla baseline, registrar el fallo previo y separar su corrección funcional de la refactorización estructural.

## Orden de implementación por feature

Prioridad recomendada: línea base → reglas/ownership → auth (piloto) → orders y ordercreation → collection → certificate → sync → dashboard/profile/shell → decisión de módulos Gradle. Seguridad, pruebas y DI se validan en cada etapa, no se posponen a una limpieza final.

## Checklist de Definition of Done

- [ ] `:app` compila en debug y release.
- [ ] `presentation -> domain <- data` se respeta.
- [ ] `domain` no importa Android, Retrofit, OkHttp, DTO ni `NetworkError`.
- [ ] No hay mapping de DTO a dominio dentro de los DTO.
- [ ] El ViewModel expone `StateFlow` inmutable y usa `viewModelScope`.
- [ ] `LoginRoute` y `LoginScreen` están separados y el Screen es stateless.
- [ ] Existe navegación Compose tipada para las rutas reales.
- [ ] El password se cifra antes del DTO y su contenido no se altera con `trim()`.
- [ ] El JWT solo se guarda con almacenamiento cifrado.
- [ ] `AuthInterceptor` aplica el Bearer token.
- [ ] 401 limpia la sesión y 403 muestra sin permiso.
- [ ] El logging redacta Authorization y no incluye PII ni secretos.
- [ ] Las URLs no reales están fuera del código fuente.
- [ ] Las dependencias están en `libs.versions.toml`.
- [ ] No quedan `!!`, `GlobalScope`, `runBlocking`, LiveData ni Log de datos sensibles.
- [ ] MockK/Turbine están disponibles y las pruebas cubren ViewModel, UseCase, repositorio y mapper.
- [ ] Cada pantalla nueva tiene preview para su composable stateless.
- [ ] No hay secretos, tokens, claves privadas, keystores ni datos sensibles en código, tests, logs o previews.
- [ ] `SessionStorage` cifra el token y usa Android Keystore/DataStore cifrado sin SharedPreferences planas.
- [ ] `AuthInterceptor` central agrega Authorization y redacta o evita toda exposición de PII/tokens en logging.
- [ ] 401 limpia sesión y navega al login; 403 se representa como sin permiso.
- [ ] No se habilita HTTP en claro ni se desactiva la validación de certificados.
- [ ] Las URLs y configuraciones sensibles se suministran por BuildConfig/CI/local.properties sin commitear valores reales.
- [ ] Se confirma el usuario antes de instalar dependencias, cambiar configuración de seguridad o llamar servicios reales.
- [ ] Los cambios se realizan en rama propia y el diff se revisa antes de cada commit.
- [ ] La entrega incluye la sección `Riesgos de seguridad` con severidad, ubicación, riesgo y recomendación.
