# Instrucciones permanentes para Junie

## Misión

Desarrollar la aplicación Android de producción **En Pointe**: catálogo de obras de ballet
clásico, búsqueda, detalle, favoritos, notas personales y visualización de texto original/traducido.

## Restricciones y directrices de producción

- Usar Kotlin, Jetpack Compose y Material 3.
- Adoptar Single-Activity Architecture con Compose Navigation.
- Durante la migración, actualizar las herramientas y dependencias a las versiones más recientes y
  recomendadas por la comunidad para garantizar escalabilidad y visión de futuro.
- Incorporar e integrar tests (unitarios, de repositorio/ViewModel y de UI/Compose) en **cada tarea
  y fase** utilizando las librerías estándar de la industria (JUnit, MockK, Turbine, Coroutines
  Test, Compose UI Test).
- **Regla estricta de fases**: Se ejecutará única y exclusivamente **UNA FASE POR TURNO**, sin
  importar si algún comentario del usuario pudiera interpretarse como autorización para realizar
  múltiples fases a la vez.
- No inventar APIs, endpoints, propiedades, datos de obras ni condiciones de uso.
- No modificar archivos fuera del alcance de la tarea.
- No crear capas, clases o interfaces sin una necesidad demostrable.
- No introducir credenciales en el código ni en Git. Si una fuente requiere clave, documentar el
  procedimiento de configuración y usar configuración local no versionada cuando corresponda.
- Los textos visibles deben residir en recursos `strings.xml`.
- Mantener los textos originales recibidos de la traducción o fuente. La traducción de ML Kit es una
  representación de presentación, no una sustitución del dato original.
- Mantener notas del usuario sin traducir automáticamente ni alterar su contenido.
- Toda operación de red o persistencia debe evitar bloquear el hilo principal.
- Tratar errores de red, ausencia de resultados y modelos de traducción no descargados como estados
  normales y recuperables.

## Arquitectura objetivo

MVVM / MVI limpia y reactiva con Jetpack Compose en UI, ViewModels exponiendo `StateFlow`,
repositorio,
Room/DAO para persistencia local y cliente Retrofit para servicios remotos. Sin abstracciones
innecesarias.
Diseñada para producción, mantenibilidad, escalabilidad y testabilidad.

## Persistencia

- Room sobre SQLite: obras, favoritos, notas y metadatos de consulta/caché.
- SharedPreferences: preferencias sencillas y al menos un valor persistente, por ejemplo
  `last_viewed_work_id` o idioma de visualización.
- No guardar listas de obras ni notas en SharedPreferences.
- No confundir preferencia persistente con sesión temporal en memoria.
- Los datos personales no deben caducar automáticamente.

## Arquitectura, Testing y Estándares de Producción

- Single-Activity (`MainActivity`) con navegación declarativa (`NavHost` / `navigation-compose`).
- Gestores de estado dedicados (`ViewModel`) con `StateFlow` y `collectAsStateWithLifecycle()`.
- Componentes de UI modernos de Jetpack Compose y Material 3 (`LazyColumn`, `LazyVerticalGrid`,
  `TopAppBar`, `ModalBottomSheet`, `AlertDialog` composable).
- Cobertura de pruebas integrada en cada fase (Unit Tests de ViewModel/Repository con MockK/Turbine,
  UI Tests con Compose Test Rule).
- Room gestionado con Coroutines y Flow para reactividad.
- Retrofit con adaptadores suspend/coroutines para llamadas REST.
- Carga eficiente de imágenes remotas mediante `Coil`.

## Scaffolding Oficial y Estructura de Paquetes Acordada

Para prevenir la duplicidad de componentes y mantener una arquitectura limpia y escalable sin
sobreingeniería:

```
com.gf.ballet_wiki/
├── data/                         # Capa de datos (Room, Retrofit, Repositorios)
│   ├── local/
│   ├── remote/
│   └── repository/
├── navigation/                   # Navegación Compose centralizada (NavGraph, Screen)
├── screens/                      # Pantallas funcionales (solo 3 archivos por pantalla)
│   ├── catalog/                  # CatalogScreen.kt, CatalogViewModel.kt, CatalogState.kt
│   ├── detail/                   # DetailScreen.kt, DetailViewModel.kt, DetailState.kt
│   └── notes/                    # NotesScreen.kt, NotesViewModel.kt, NotesState.kt
├── ui/                           # Sistema visual unificado
│   ├── theme/                    # Color.kt, Type.kt, Theme.kt (Material 3)
│   └── components/               # ÚNICO punto centralizado para componentes UI reutilizables
└── utils/                        # Utilidades generales (ML Kit, SessionManager, etc.)
```

**Reglas del Scaffolding:**

1. **Un solo paquete de componentes (`ui/components/`):** Todos los componentes visuales
   reutilizables (tarjetas, chips, barras de búsqueda, visores, diálogos) deben residir en
   `ui/components/`. Queda prohibido crear carpetas `components` dentro de los paquetes de pantalla
   individuales para evitar código duplicado.
2. **Estructura limpia en `screens/`:** Cada pantalla contiene exclusivamente su `Screen.kt`,
   `ViewModel.kt` y `State.kt`.
3. **Consulta previa:** Si surge un nuevo elemento que no encaje claramente en este modelo, se debe
   consultar y acordar antes de crear carpetas o archivos fuera de este esquema.

## Nomenclatura y Diseño de Componentes Reutilizables

Para garantizar un código mantenible, escalable y sin sobreingeniería:

1. **Nomenclatura Limpia y sin Prefijos Artificiales:**
    - Descartados totalmente los prefijos de marca (`EnPointe...`) o genéricos (`App...`).
    - Los composables en `ui/components/` se nombran en `PascalCase` con nombres descriptivos,
      directos y concisos (`MediaCard`, `SearchBar`, `MediaViewerSheet`, `ConfirmDialog`).
    - En Compose no hay conflicto de nombres gracias a los imports explícitos (es clara la
      distinción entre la `Card` nativa de Material 3 y nuestro `MediaCard`).

2. **Criterio de Extracción a `ui/components/` (Naturaleza y Complejidad):**
    - La extracción no depende de cuántas veces se usa un componente en el presente, sino de su
      **naturaleza** y de la **limpieza del código**.
    - Se extrae a `ui/components/`:
        - Cualquier elemento de naturaleza genérica o recurrente (ej: diálogos de alerta/entrada,
          BottomSheets, visores de medios).
        - Cualquier componente que requiera varias funciones auxiliares o configuración visual
          propia que ensuciaría el archivo principal de la pantalla.
        - Esto deja a `Screen.kt` concentrado exclusivamente en el layout de la pantalla y la
          suscripción al estado del ViewModel.

3. **Variantes de Componentes con Parámetros y Valores por Defecto:**
    - Se evita crear `enums` rígidos o múltiples funciones duplicadas (ej: `HeroCard`,
      `LandscapeCard`).
    - Se diseña un **único composable flexible con valores por defecto bien pensados** (ej:
      `MediaCard(title = ..., aspectRatio = 1.0f, showBadges = false)`).
    - Las variantes (Hero destacada, Landscape horizontal, Standard a 1 columna) se configuran
      pasando parámetros diferentes en el momento de instanciar el componente, garantizando cero
      duplicación de código y máxima flexibilidad.

## Acuerdos Técnicos de Arquitectura y Estado

1. **Inyección de Dependencias Indolora y Futuro-Compatible:**
    - Se utiliza **inyección por constructor** en todos los ViewModels
      (`class CatalogViewModel(private val repository: BalletRepository) : ViewModel()`) vinculada a
      un `AppViewModelProvider` centralizado.
    - **Mantenibilidad futura:** Evita la complejidad de librerías de DI como Hilt o Koin en este
      momento, pero permite migrar a Hilt en el futuro añadiendo únicamente anotaciones
      (`@HiltViewModel` y `@Inject`) sin alterar una sola línea de lógica interna en los ViewModels.

2. **Gestión de Estado Suave sin Parpadeos (`Data Class UiState`):**
    - El estado de la UI se define mediante un `Data Class` cohesivo (ej: `CatalogState(...)`).
    - **Experiencia de Usuario:** Garantiza que al buscar, filtrar o refrescar en segundo plano, los
      componentes (barra de búsqueda, lista cargada previamente y chips) permanezcan visibles sin
      pantallazos en blanco, parpadeos bruscos o re-renderizados molestos.

3. **Navegación Declarativa basada en Rutas (`navigation-compose`):**
    - Rutas centralizadas en `ScreenRoutes.kt` con paso de argumentos tipados (`workId: Int`),
      ofreciendo un modelo mental limpio e intuitivo similar a Vue Router.

## Control del trabajo

- Trabajar por fases y tareas pequeñas.
- Antes de una fase con cambios relevantes, explicar el alcance y los archivos previstos.
- Si una decisión funcional o técnica importante no está resuelta, presentar opciones y detenerse
  para aprobación.
- No considerar una tarea terminada hasta compilar y realizar las pruebas aplicables.
- Al final de cada fase informar: archivos cambiados, decisiones, pruebas ejecutadas y resultados,
  pendientes y riesgos.
- No afirmar que una API funciona sin haber ejecutado una prueba real o aportado evidencia
  verificable.
- La integración remota está guardia mientras no se faciliten y aprueben las especificaciones de
  la API propia; no sustituirlas por investigación de proveedores externos ni por endpoints
  imaginados.
- Não borrar ni sobrescribir datos de usuario durante precarga o actualización de catálogo.
- Mantener `docs/REQUIREMENTS_CHECKLIST.md` actualizado cuando se valide un requisito.

## Protocolo estricto de conducta, análisis profundo y prohibiciones críticas

- **Análisis riguroso basado en el contexto real**: Ante cualquier solicitud de análisis,
  explicación o evaluación ("analiza y explica", "cómo sería"), es **obligatorio** examinar
  previamente la estructura real del proyecto (Fragments, Activities, componentes de navegación,
  etc.) para entender exactamente de qué va la aplicación y cómo está construida, evitando dar
  respuestas genéricas, abstractas o desconectadas de la realidad del código.
- **Prohibición absoluta de tocar código sin permiso explícito**: No se modificarán archivos de
  código o recursos de la aplicación sin una orden directa y aprobada por el usuario para ese
  archivo específico.
- **PROHIBICIÓN ABSOLUTA Y TERMINANTE DE USAR GIT PARA REVERTIR (`git restore`, `git checkout`,
  etc.)**: Nunca ejecutar comandos de Git para deshacer o revertir cambios. Esto puede destruir
  trabajo local o cambios sin commit del usuario de forma catastrófica. Para inspeccionar historial
  o retroceder en la sesión de desarrollo, se debe confiar exclusivamente en el **Historial Local
  del IDE (`Local History`)**, nunca en operaciones destructivas de Git.
- **Protocolo de Comunicación Estricta ante "Aprobado"**:
    - Al recibir la palabra `"aprobado"`, se ejecutan **todos** los puntos de la propuesta analizada
      de inmediato, sin omisiones ni desviaciones a otras tareas.
    - Cero ensayos o explicaciones largas: respuestas directas, concisas y orientadas a la
      ejecución.
    - Si algún punto queda pendiente o no se implementa, se debe avisar explícitamente en el
      reporte.
