# Lista de compras

Este documento describe el comportamiento de la lista de compras. Es el requisito principal de la app:
la lista se reutiliza en cada compra y no acumula duplicados.

## Ciclo de un artículo

```
        escribir / sugerencia                    tocar casilla
  ───────────────────────────►  PENDIENTE  ─────────────────────►  COMPRADO
                                   ▲                                   │
                                   │  tocar casilla, escribirlo otra   │
                                   └──── vez o elegir la sugerencia ───┘
```

- Al marcar un artículo pasa a la sección **Comprados** y queda tachado. No se borra.
- Al desmarcarlo vuelve al final de los pendientes, como si se acabara de agregar.
- *Desmarcar todo* devuelve todos los comprados a pendientes en su orden original. Sirve para repetir
  la compra de la semana.
- *Borrar comprados* sí elimina los artículos marcados, para limpiar la lista cuando se quiera.

## Reutilizar en lugar de duplicar

Cada artículo guarda su texto original (`Azúcar morena`) y una clave normalizada (`azucar morena`). La
clave se obtiene así:

1. Se quitan los espacios de los extremos y se compactan los internos.
2. Se descompone el texto en Unicode (NFD) y se eliminan las marcas diacríticas (tildes, diéresis y la
   virgulilla de la ñ).
3. Se pasa a minúscula.

Al agregar un texto, el repositorio busca su clave en la lista:

| La lista ya tiene la clave… | Resultado |
|:---|:---|
| No | Se crea el artículo |
| Sí, como comprado | Se desmarca y pasa al final de los pendientes |
| Sí, como pendiente | No cambia nada y se muestra un aviso breve |

La búsqueda y la escritura ocurren en la misma transacción, y el índice único de la tabla impide
duplicados aunque dos operaciones coincidan.

La ñ se compara como n. Así las sugerencias funcionan aunque se escriba sin acentos (`pina` encuentra
`Piña`), a cambio de que dos artículos que solo difieren en esa letra se consideren el mismo, algo poco
común en una lista de compras.

## Editar un artículo

Al mantener presionada una fila, su texto se convierte en un campo editable con el teclado abierto.
Tocar la fila sigue marcando y desmarcando, así que la edición no estorba mientras se compra.

El cambio se guarda una sola vez, cuando el campo se cierra: al confirmar con el teclado, al tocar
fuera, al presionar atrás, al editar otro artículo o al salir de la lista. Si el texto queda vacío, el
artículo conserva su nombre anterior.

Al renombrar se aplica la misma regla de no duplicar:

| El nuevo nombre… | Resultado |
|:---|:---|
| No existe en la lista | El artículo cambia de nombre y conserva su estado y su lugar |
| Solo cambia mayúsculas o tildes | Se actualiza el texto |
| Ya lo tiene otro artículo | Se unen en uno (`ItemMerge`): queda pendiente si alguno de los dos lo estaba, en el lugar del editado si este era el pendiente; si ambos estaban comprados, sigue comprado |

## Predictor de artículos

Mientras se escribe aparecen hasta cuatro sugerencias encima del campo de texto. Las calcula
`SuggestionEngine`, una función pura que recibe lo escrito, los artículos de la lista actual y los de las
demás listas.

**Qué se sugiere**

- Los artículos **comprados de esta lista** (ícono ↻ y etiqueta *desmarcar*). Elegirlos los desmarca.
- Los artículos de **otras listas** que no estén en esta (ícono + y etiqueta *otra lista*). Elegirlos los
  agrega.
- Nunca se sugiere algo que ya está pendiente en la lista actual.

**Cómo se ordena**, con la clave normalizada de lo escrito:

1. Tipo de coincidencia: exacta, luego *empieza con*, luego *alguna palabra empieza con* (`desc`
   encuentra `Leche descremada`) y al final *contiene*.
2. Origen: primero los comprados de esta lista, después los de otras listas.
3. Uso: los artículos que aparecen en más listas van primero.
4. Desempate: el texto más corto y luego el orden alfabético.

Las sugerencias se recalculan en memoria con cada tecla, fuera del hilo principal. Con el volumen de una
lista personal (cientos de artículos) es un recorrido lineal muy barato, y evita una consulta a la base
de datos por tecla.

Las pruebas de estas reglas están en `app/src/test/.../domain/`: `SuggestionEngineTest.kt`,
`TextNormalizerTest.kt` e `ItemMergeTest.kt`.
