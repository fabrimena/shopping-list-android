# Shopping List

[![CI](https://github.com/fabrimena/shopping-list-android/actions/workflows/ci.yml/badge.svg?branch=develop)](https://github.com/fabrimena/shopping-list-android/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/fabrimena/shopping-list-android)](https://github.com/fabrimena/shopping-list-android/releases/latest)

App de notas para Android con una lista de compras que se reutiliza: los artículos se marcan al
comprarlos y, cuando se vuelven a necesitar, se desmarcan desde el mismo campo de texto en lugar de
escribirse de nuevo. Es nativa (Kotlin y Jetpack Compose), funciona sin conexión y tiene un tema
oscuro y minimalista.

## Propósito

La app se desarrolló para cubrir requisitos que no cumplía la aplicación de notas que trae el
teléfono. Con esa app, la lista de compras crecía con artículos repetidos y no había forma rápida de
reutilizar lo que ya se había comprado. Los requisitos fueron:

- Casillas que se marcan y se desmarcan con un toque.
- Un predictor de palabras que, al escribir algo que ya estaba marcado, lo sugiere y lo desmarca, para
  que la lista no acumule duplicados.
- Que la app sea rápida y fluida antes que tener muchas opciones: notas normales y la lista de compras.

## Funcionalidades

- **Notas de texto** con título, guardado automático y limpieza de notas vacías.
- **Listas de compras**
  - Marcar y desmarcar artículos tocando la casilla o la fila.
  - Sección de comprados plegable, ordenada del más reciente al más antiguo.
  - Sugerencias al escribir: primero los artículos comprados de la lista (se desmarcan al elegirlos) y
    luego los de otras listas. No distingue mayúsculas, tildes ni espacios de más.
  - Si se escribe a mano un artículo que ya está comprado, también se desmarca en lugar de duplicarse.
  - Editar el texto de un artículo manteniéndolo presionado. Si el nuevo nombre ya existe en la lista,
    los dos se unen en uno.
  - Desmarcar todo, borrar comprados y quitar artículos individuales.
- **Interfaz** oscura, de pantalla completa (edge-to-edge) y con transiciones cortas.
- **Respaldo**: la base de datos entra en el respaldo automático de Android.

## Instalación

1. Desde el teléfono, abre la sección [Releases](https://github.com/fabrimena/shopping-list-android/releases/latest)
   y descarga `shopping-list-vX.Y.Z.apk`.
2. Abre el archivo. La primera vez Android pide permitir la instalación de apps desde el navegador o el
   gestor de archivos.
3. Para actualizar, instala el APK de la versión nueva encima de la anterior: las notas se conservan
   porque todas las versiones se firman con la misma llave.

Requiere Android 8.0 (API 26) o posterior.

## Tecnologías

| Área | Elección |
|:---|:---|
| Lenguaje | Kotlin 2.0 |
| Interfaz | Jetpack Compose con Material 3 |
| Persistencia | Room (SQLite) con Flows de corrutinas |
| Navegación | Navigation Compose |
| Arquitectura | MVVM con un repositorio y dependencias manuales |
| Build | Gradle 8.11 con version catalog, R8 y reducción de recursos en release |
| CI/CD | GitHub Actions: lint, pruebas y APK de debug en cada push; APK firmado en cada release |

## Estructura del repositorio

```
.
├── app/
│   └── src/
│       ├── main/java/com/fabrimena/shoppinglist/
│       │   ├── data/local/        Entidades, DAOs y base de datos de Room
│       │   ├── data/repository/   Repositorio: única entrada a los datos
│       │   ├── domain/            Normalizador de texto y motor de sugerencias (Kotlin puro)
│       │   └── ui/                Tema, componentes, navegación y una carpeta por pantalla
│       └── test/                  Pruebas unitarias del dominio
├── docs/                          Documentación técnica
├── signing/                       Llave de firma de release, cifrada
├── .github/workflows/             CI y publicación de releases
└── gradle/libs.versions.toml      Versiones de todas las dependencias
```

## Compilar localmente

Requisitos: JDK 17 y el Android SDK (o Android Studio).

```bash
./gradlew testDebugUnitTest   # pruebas unitarias
./gradlew assembleDebug       # APK de debug en app/build/outputs/apk/debug/
./gradlew installDebug        # instala en un dispositivo conectado por USB
```

El build de debug usa el sufijo `.debug` en el ID de la app, así que puede convivir con la versión
instalada desde Releases.

## Documentación

El índice está en [docs/README.md](docs/README.md): arquitectura, funcionamiento de la lista de compras
y flujo de trabajo (ramas, commits, CI y releases).

## Licencia

[MIT](LICENSE)
