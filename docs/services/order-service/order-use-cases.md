# Casos de uso — Order Service

## 1. Actores

| Actor | Responsabilidad |
|---|---|
| Usuario autenticado | Administra su carrito y consulta sus órdenes. |
| Administrador | Consulta las órdenes de todos los usuarios. |


## 3. Reglas generales

- El usuario debe estar autenticado mediante un token valido.
- Cada usuario puede operar únicamente sobre su propio carrito.
- Cada usuario tiene como máximo un carrito.


## 4. Catálogo

| ID | Caso de uso | Actor principal | Estado |
|---|---|---|---|
| CU-01 | Consultar carrito | Usuario autenticado | Borrador |
| CU-02 | Agregar producto | Usuario autenticado | Borrador |
| CU-03 | Modificar cantidad | Usuario autenticado | Borrador |
| CU-04 | Eliminar producto | Usuario autenticado | Borrador |
| CU-05 | Vaciar carrito | Usuario autenticado | Borrador |

## 5. Detalle de casos de uso

### CU-01 — Consultar carrito

| Campo | Descripción |
|---|---|
| Actores | Usuario autenticado. |
| Precondición | El usuario tiene una sesión válida y su identidad se obtiene del JWT validado. |
| Postcondición | El usuario obtiene el contenido de su carrito o una representación vacía. No se crean ni modifican registros. |
| Objetivo | Consultar los productos, cantidades, precios de referencia, subtotales y total del carrito propio. |
| Versión | 1.0 |
| Fecha | Pendiente de completar. |

#### Flujo principal

1. El usuario solicita consultar su carrito.
2. El sistema verifica si existe un carrito activo asociado al identificador del usuario autenticado.
3. El sistema recupera los ítems del carrito.
4. El sistema calcula el subtotal de cada ítem, la cantidad total de unidades y el total del carrito.
5. El sistema devuelve el carrito con sus productos e importes.

#### Flujos alternativos y errores

| Paso | Condición | Comportamiento del sistema |
|---|---|---|
| 1.1 | La autenticación no existe o no es válida. | El sistema rechaza la solicitud e informa que se requiere autenticación. No devuelve datos del carrito. |
| 2.1 | No existe un carrito activo asociado al identificador del usuario. | Mensaje: “No existe carrito asociado al identificador del usuario”. El sistema devuelve una representación de carrito vacío, sin crear un registro. |
| 3.1 | El carrito existe, pero no contiene ítems. | El sistema devuelve el carrito con una lista de productos vacía, cantidad total de unidades cero y total cero. |
| 2.2 / 3.2 | No es posible consultar la base de datos. | El sistema informa que no pudo consultar el carrito. No presenta la falla como un carrito vacío. |