# Arquitectura

La app sigue MVVM con tres capas. Cada pantalla tiene un ViewModel, los ViewModels solo hablan con el
repositorio y el repositorio es el único que usa Room.

```
 ui/ (Compose)            ViewModel                 data/repository          data/local (Room)
┌──────────────┐  estado  ┌──────────────────┐ suspend ┌────────────────┐ DAO ┌──────────────┐
│ HomeScreen   │◄─────────│ HomeViewModel    │────────►│                │────►│ notes        │
│ NoteEditor   │  eventos │ NoteEditorVM     │         │ NotesRepository│     │ list_items   │
│ ShoppingList │─────────►│ ShoppingListVM   │◄────────│                │◄────│ (SQLite)     │
└──────────────┘          └────────┬─────────┘  Flow   └────────────────┘     └──────────────┘
                                   │
                                   ▼
                          domain/ (Kotlin puro)
                          TextNormalizer, SuggestionEngine
```

## Capas

| Capa | Paquete | Responsabilidad |
|:---|:---|:---|
| Interfaz | `ui/` | Composables sin lógica de negocio. Reciben el estado y avisan de los eventos del usuario. |
| Estado | `ui/*/…ViewModel` | Combina los Flows del repositorio en un estado inmutable y ejecuta las acciones. |
| Dominio | `domain/` | Reglas puras: normalización de texto y predicción de artículos. Se prueban sin Android. |
| Datos | `data/` | Room (entidades, DAOs y base de datos) y el repositorio que agrupa las operaciones en transacciones. |

Las dependencias se crean a mano en `AppContainer`, que vive en la clase `Application`. Para una app
de este tamaño, un framework de inyección como Hilt solo agregaría tiempo de arranque y de compilación.

## Flujo de datos

1. Los DAOs exponen las consultas como `Flow`. Room vuelve a emitir cuando cambia la tabla.
2. Cada ViewModel combina esos Flows con `combine`, calcula el estado en `Dispatchers.Default` y lo
   publica como `StateFlow`.
3. La interfaz lo lee con `collectAsStateWithLifecycle`, así que deja de escuchar en segundo plano.
4. Las acciones del usuario llaman funciones `suspend` del repositorio. No hace falta actualizar la UI
   a mano: el cambio vuelve solo por el Flow.

Los textos que se están escribiendo (título, contenido y campo de artículos) son la excepción: viven en
el ViewModel como `mutableStateOf` y se guardan con un *debounce* de 400 ms. Si cada tecla pasara por la
base de datos, el cursor saltaría y habría escrituras innecesarias. También se guarda al pasar a
segundo plano (`ON_STOP`) y al salir del editor. Estos guardados usan un ámbito de aplicación, porque
el del ViewModel ya se está cancelando.

## Modelo de datos

```
notes                                   list_items
┌──────────────┬─────────┐              ┌──────────────┬─────────┐
│ id (PK)      │ INTEGER │◄──────┐      │ id (PK)      │ INTEGER │
│ type         │ TEXT    │       └──────│ note_id (FK) │ INTEGER │
│ title        │ TEXT    │              │ text         │ TEXT    │
│ content      │ TEXT    │              │ normalized   │ TEXT    │
│ created_at   │ INTEGER │              │ checked      │ INTEGER │
│ updated_at   │ INTEGER │              │ position     │ INTEGER │
└──────────────┴─────────┘              │ checked_at   │ INTEGER │
                                        └──────────────┴─────────┘
```

- `type` distingue nota de texto (`TEXT`) y lista de compras (`CHECKLIST`).
- `list_items` tiene un índice único sobre `(note_id, normalized)`. Es la garantía, a nivel de base de
  datos, de que una lista no repite artículos.
- `position` ordena los pendientes y `checked_at` ordena los comprados.
- Borrar una nota borra sus artículos dentro de la misma transacción.

## Decisiones de rendimiento

| Decisión | Motivo |
|:---|:---|
| R8 con `minify` y `shrinkResources` en release | APK más pequeño y código optimizado |
| `profileinstaller` | Instala los *baseline profiles* que traen Compose y las demás librerías, para que el arranque y el primer desplazamiento no dependan del JIT |
| Fondo oscuro en el tema de la ventana y en el *splash* | Evita el destello blanco antes del primer cuadro de Compose |
| Listas *lazy* con `key` y `contentType` | Compose reutiliza las filas y anima los movimientos con `animateItem` |
| Sugerencias calculadas en memoria | Con cientos de artículos, filtrar en memoria es más rápido que una consulta por cada tecla |
| Transiciones de 160 a 220 ms | La navegación se siente inmediata (las de Navigation duran 700 ms por defecto) |
| Sin colores dinámicos ni fuentes descargables | Menos trabajo al arrancar y el mismo aspecto en cualquier teléfono |
