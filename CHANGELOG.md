# Changelog

Todos los cambios relevantes del proyecto se registran en este archivo.

El formato sigue [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/) y el proyecto usa
[versionado semántico](https://semver.org/lang/es/).

## [Sin publicar]

## [1.1.0] - 2026-12-11

### Agregado

- Edición del texto de un artículo al mantener presionada su fila. Se guarda al confirmar, tocar
  fuera, presionar atrás o salir de la lista.
- Si un artículo se renombra con el nombre de otro que ya está en la lista, ambos se unen en uno en
  lugar de quedar duplicados.

## [1.0.0] - 2026-12-10

### Agregado

- Notas de texto con título, guardado automático y borrado de notas vacías al salir.
- Listas de compras con casillas que se marcan y desmarcan, y sección de comprados plegable.
- Sugerencias al escribir un artículo: los comprados de la lista se desmarcan al elegirlos y los de
  otras listas se agregan. La comparación ignora mayúsculas, tildes y espacios de más.
- Al escribir a mano un artículo que ya está comprado, se desmarca en lugar de duplicarse.
- Opciones de lista: desmarcar todo, borrar comprados y eliminar lista.
- Pantalla de inicio con vista previa de cada nota y de los pendientes de cada lista.
- Tema oscuro minimalista, pantalla completa e ícono adaptable con versión monocromática.
- Integración continua con lint, pruebas unitarias y APK de debug.
- Compilación automática del APK firmado al publicar un release, que queda adjunto al release.

[Sin publicar]: https://github.com/fabrimena/shopping-list-android/compare/v1.1.0...HEAD
[1.1.0]: https://github.com/fabrimena/shopping-list-android/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/fabrimena/shopping-list-android/releases/tag/v1.0.0
