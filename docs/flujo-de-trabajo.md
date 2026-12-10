# Flujo de trabajo

## Ramas

```
main      ●────────────────────────────────●──────────►   versiones publicadas (tags vX.Y.Z)
           \                              /
develop     ●───●───────●───────●───────●───────────►   integración
                 \     / \     / \     /
feat/…            ●───●   ●───●   ●───●                   una rama por cambio
```

| Rama | Uso |
|:---|:---|
| `main` | Solo recibe merges de `develop` cuando hay una versión lista. Cada merge lleva un tag. |
| `develop` | Rama de integración. La CI debe estar en verde antes de pasar a `main`. |
| `feat/<tema>` | Funcionalidades nuevas. |
| `fix/<tema>` | Correcciones. |
| `docs/<tema>` | Solo documentación. |

Las ramas se integran con `--no-ff` para que el historial muestre qué commits pertenecen a cada cambio.

## Commits

Formato: `tipo: descripción en minúscula que termina en punto.`

| Tipo | Uso |
|:---|:---|
| `new` | Algo que no existía: archivos, pantallas, workflows |
| `edit` | Cambios a algo que ya existía, sin corregir un error |
| `fix` | Corrección de un error |

Ejemplo: `fix: el campo de articulos ya no pierde el foco al elegir una sugerencia.`

## Integración continua

`.github/workflows/ci.yml` corre en cada push o pull request a `main` y `develop`:

1. Valida el Gradle wrapper.
2. `lintDebug`
3. `testDebugUnitTest`
4. `assembleDebug`, y sube el APK de debug y los reportes como artefactos (14 días).

## Publicar una versión

1. En `develop`, sube `versionCode` (+1) y `versionName` en `app/build.gradle.kts`.
2. Mueve lo de *Sin publicar* a una sección nueva en `CHANGELOG.md`.
3. Integra `develop` en `main` y crea el tag con el mismo número:

   ```bash
   git checkout main
   git merge --no-ff develop
   git tag -a v1.1.0 -m "v1.1.0"
   git push origin main --tags
   ```

4. `.github/workflows/release.yml` verifica que el tag coincida con `versionName`, corre las pruebas,
   compila el APK firmado, comprueba que no quedó firmado con la llave de debug y lo publica en Releases
   con su SHA-256 y las notas del changelog.

## Firma del APK

Android solo instala una actualización si está firmada con la misma llave que la versión instalada.
Por eso la llave de release es única y vive fuera del repositorio (`*.jks` está en `.gitignore`).

El workflow de release la lee de estos secretos del repositorio
(*Settings → Secrets and variables → Actions*):

| Secreto | Contenido |
|:---|:---|
| `SIGNING_KEYSTORE_BASE64` | El archivo `.jks` codificado en base64 (`base64 -w0 release.jks`) |
| `SIGNING_STORE_PASSWORD` | Contraseña del keystore |
| `SIGNING_KEY_ALIAS` | Alias de la llave |
| `SIGNING_KEY_PASSWORD` | Contraseña de la llave (en PKCS12 es la misma del keystore) |

Para compilar un release firmado en local se exportan las mismas variables que usa
`app/build.gradle.kts`: `SIGNING_KEYSTORE_PATH`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` y
`SIGNING_KEY_PASSWORD`. Sin ellas, `assembleRelease` firma con la llave de debug.

> Si se pierde la llave no se pueden publicar actualizaciones compatibles: habría que desinstalar la app
> (y perder las notas) para instalar una versión firmada con una llave nueva. Guarda una copia del `.jks`
> y su contraseña en un lugar seguro.
