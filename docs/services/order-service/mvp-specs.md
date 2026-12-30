# Tech Spec: order-service

## 1. Contexto y Objetivo

Este documento define las especificaciones y decisiones tomadas para el desarrollo del MVP de Order Service. Order administra el carrito de compras del usuario autenticado y el registro histórico de las órdenes.

## 2. Alcance (Scope)

### In Scope 

* Consultar el carrito propio con su lista de ítems, cantidad de items e importe total.
* Devolver como vacío un carrito inexistente, sin crear registros durante la consulta.
* Creacion y recuperacion de carritos asociados a cada usuario 
* Agregar productos, modificar cantidades, eliminar productos y vaciar el carrito. 
* Validar productos mediante la API REST de Product, incluyendo existencia, precio y disponibilidad según sus capacidades.
* Calcular subtotales y el importe agregado del carrito en el backend.
* Implementar checkout en dos pasos: preview y confirmación explícita.
* Generar órdenes, conservar sus datos históricos y permitir la consulta del historial y detalle propios.
* Permitir al administrador consultar órdenes de todos los usuarios y sus detalles.
* Tener persistencia propia para carritos, ítems e historial de ordenes. 
* Autenticacion mediante JWT y los roles USER/ADMIN.

### Out of Scope

* Procesamiento de pagos, pasarelas, caja e intereses.
* Envíos, cancelaciones y modificación de órdenes confirmadas.
* Autenticación propia de Order o duplicación de la administración de usuarios y catálogo.
* Acceso directo a las bases de Auth o Product, tablas espejo, entidades JPA compartidas o relaciones de base de datos entre servicios.
* RabbitMQ, eventos, CQRS, Saga, Transactional Outbox, Redis y nuevos microservicios, conforme a las restricciones iniciales.
---

## 3. Reglas de Negocio

### Identidad y autorización

* Todas las operaciones requieren autenticación válida.
* La identidad y los roles se obtienen del JWT validado. 
* El usuario solamente puede consultar y modificar su carrito y consultar sus propias órdenes.
* ADMIN puede consultar y modificar todas las órdenes y carritos.

### Reglas del dominio

* Cada usuario tiene como máximo un carrito activo.
* Los productos deben existir y las cantidades deben ser enteras mayores que cero.
* El cliente selecciona producto y cantidad; los precios provienen de Product y los importes se calculan en el backend.
* El subtotal de cada ítem es precio unitario por cantidad; el importe agregado es la suma de los subtotales.
* Toda orden pertenece a un usuario. Un usuario puede tener muchas órdenes.

---
## 4. Modelo de Datos


```mermaid
erDiagram
    Cart {
        Long id
        Long userId
        BigDecimal subtotal
        LocalDateTime createdAt
    }


    CartItem {
        Long id
        Long cartId
        Long productId
        String productName
        BigDecimal unitPrice
        Integer quantity
    }
```

```mermaid
erDiagram
    Order {
        Long id
        Long userId
        BigDecimal subtotal
        LocalDateTime createdAt
    }


    OrderItem {
        Long id
        Long cartId
        Long productId
        String productName
        BigDecimal unitPrice
        Integer quantity
    }
```

### 4.1 Tablas en la base de datos
### carts

| Campo | Tipo de dato MySQL | Propósito |
|---|---|---|
| `id` | `BIGINT` | Identificador del carrito. |
| `user_id` | `BIGINT` | Propietario. |
| `subtotal` | `BIGINT` | Importe agregado según el nombre actual; estrategia de mantenimiento pendiente. |
| `created_at` | `DATETIME` | Fecha de creación. |



### cart_items

| Campo | Tipo de dato MySQL | Propósito |
|---|---|---|
| `id` | `BIGINT` | Identificador del ítem. |
| `cart_id` | `BIGINT` | Carrito al que pertenece. |
| `product_id` | `BIGINT` | Referencia al producto en Product. |
| `product_name` | `VARCHAR(100)` | Nombre de referencia. |
| `unit_price` | `DECIMAL` | Precio unitario de referencia. |
| `quantity` | `INT` | Cantidad seleccionada. |

Cada carrito contiene sus ítems. El subtotal de un ítem se obtiene de `unitPrice × quantity`. El uso de `unit_price` alinea la especificación con el modelo y sustituye el nombre previo `product_price` de `Doc.md`.

### Order / orders — modelo inicial pendiente de implementación

* `id` (PK), `user_id`, `status`, `total` y `created_at`.
* `status` conserva el requisito inicial de registrar el estado; valores y transiciones pendientes de definición.

### OrderItem / order_items — modelo inicial pendiente de implementación

* Identificador del ítem, `order_id`, `product_id`, `product_name`, `unit_price`, `quantity` y `subtotal`.
* `order_id` relaciona el detalle con su orden; nombre y precio son históricos.
* Las definiciones SQL finales y sus restricciones se acordarán al desarrollar órdenes.

### Diferencias de persistencia pendientes de conciliar

* Se acordó una base propia `order_db` y Compose apunta a ella, pero el `init.sql` actual crea las tablas del carrito dentro de `cart_db`. No se interpreta esta diferencia como una decisión aprobada de separar bases; debe alinearse antes de validar la persistencia.
* El script actual declara `user_id UNIQUE`, que limita a un carrito total por usuario. La regla inicial es un carrito activo y permite iniciar otro después del checkout; falta definir cómo se garantiza ese ciclo.
* El script conserva `status = 'NOT VERIFIED'`, pero el modelo `Cart` actual no lo incluye. No hay un diseño definitivo de estados del carrito ni de preview.
* El modelo Java utiliza `BigDecimal`; el script actual declara `subtotal BIGINT` y `unit_price DECIMAL` sin escala explícita. Precisión, escala y redondeo deben alinearse antes de probar importes.
* Las restricciones de relación carrito-ítem, unicidad de producto por carrito y cantidades válidas se definirán y verificarán al cerrar las operaciones de escritura.

---

## 5. Contratos de API (Endpoints)

### Carrito

| Método | Endpoint | Descripción | Estado del contrato |
|---|---|---|---|
| GET | `/api/cart/` | Consulta el carrito con sus ítems o devuelve una representación vacía. No crea registros. | Comportamiento definido; implementación por alinear. |
| POST | `/api/cart/item` | Agregar producto al carrito. | Ruta inicial propuesta; entrada, respuesta y errores pendientes. |
| PUT | `/api/cart/item` | Modificar cantidad de un producto existente. | Ruta inicial propuesta; entrada, respuesta y errores pendientes. |
| DELETE | `/api/cart/item` | Eliminar un producto del carrito. | Ruta inicial propuesta; entrada, respuesta y errores pendientes. |
| DELETE | `/api/cart/empty` | Vaciar el carrito. | Ruta inicial propuesta; respuesta y tratamiento de ausencias pendientes. |
| GET | `/api/cart/check` | Validar productos y precios para preview. | Propuesta heredada; método y contrato por revisar al implementar checkout. |
| POST | `/api/cart/generate` | Confirmar y generar una orden. | Propuesta heredada; contrato por definir respetando confirmación explícita e idempotencia. |

### Órdenes

| Método | Endpoint | Descripción | Estado del contrato |
|---|---|---|---|
| GET | `/api/order` | Consultar todas las órdenes, solo ADMIN. | Propuesta inicial pendiente. |
| GET | `/api/order/list` | Consultar órdenes propias; ADMIN puede consultar las de otros usuarios. | Propuesta inicial; filtros y autorización del identificador por definir. |
| GET | `/api/order/details` | Consultar detalle propio; ADMIN puede consultar cualquier orden. | Propuesta inicial; forma de indicar la orden pendiente. |

Las rutas heredadas se conservan como punto de partida, no como endpoints ya desarrollados. No se fijan payloads ni respuestas de los CRUD restantes hasta trabajarlos.

### `GET /api/cart/`

* **Descripción:** consulta el carrito propio con sus ítems e importes de referencia. No crea ni modifica registros ni valida los precios actuales del catálogo.
* **Autenticación:** Bearer JWT válido; el propietario se obtiene de la identidad autenticada.
* **Request Body (JSON):** no corresponde.
* **Comportamiento:**
  1. Buscar el carrito del usuario autenticado.
  2. Si existe, recuperar sus ítems y obtener los importes y la cantidad agregada.
  3. Si no existe, devolver una representación vacía con `id` nulo, sin crear el carrito.
  4. Si existe pero está vacío, conservar su identificador y devolver ítems vacíos y agregados en cero.
* **Response Exitosa (`200 OK`):** `CartResponse`, con los nombres actuales `id`, `quantity`, `subtotal` e `items`. `quantity` es la suma de unidades y `subtotal` el importe agregado.

  Carrito con ítems:

  ```json
  {
    "id": 25,
    "quantity": 2,
    "subtotal": 300.00,
    "items": [
      {
        "cartId": 25,
        "productId": 10,
        "unitPrice": 150.00,
        "quantity": 2
      }
    ]
  }
  ```

  Sin carrito persistido:

  ```json
  {
    "id": null,
    "quantity": 0,
    "subtotal": 0.00,
    "items": []
  }
  ```

* **Errores esperados:**
  * `401 Unauthorized`: token ausente o inválido.
  * `500 Internal Server Error`: falla inesperada de consulta; no se representa como carrito vacío.
  * No se devuelve `404` por ausencia de carrito.
* **Pendiente de implementación:** el servicio todavía devuelve una lista; debe alinearse al objeto de respuesta y conectarse al Controller.
* **Pendiente de definición:** incluir `productName` y subtotal por ítem, evitar repetir `cartId` y decidir si se expone un mensaje de carrito inexistente. Los ejemplos no adoptan esos cambios.

### Agregar producto — contrato pendiente

Reglas iniciales conservadas para definir esta operación:

* Crear o recuperar el carrito del usuario al incorporar productos.
* Consultar Product para obtener sus datos y verificar disponibilidad.
* Si el producto ya existe en el carrito, actualizar su cantidad sin duplicar el ítem. La semántica de sumar o reemplazar está pendiente.
* Definir entrada, respuesta y errores antes de completar la implementación; no se considera cerrado el contrato de POST.

### Modificar cantidad, eliminar producto y vaciar — contratos pendientes

Se conservan los objetivos del catálogo. Al abordar cada operación se definirán sus entradas, respuestas, tratamiento de recursos ausentes y reglas específicas. No se adopta todavía una respuesta común para todos los CRUD.

### Preview — decisiones iniciales conservadas

1. Recuperar el carrito del usuario autenticado y comprobar que no esté vacío.
2. Consultar nuevamente los productos en Product y validar disponibilidad y precios actuales.
3. Comparar los precios con los del carrito y calcular los importes actualizados.
4. Informar cambios y presentar los nuevos importes para su aceptación.

No se genera ninguna orden durante el preview. La validación queda asociada al usuario y al carrito correspondiente.

### Confirmación — decisiones iniciales conservadas

1. Recibir la confirmación explícita de las condiciones de la validación aceptada.
2. Consultar nuevamente Product y comprobar que precios y disponibilidad no hayan cambiado respecto de esa validación.
3. Si hubo cambios, rechazar y solicitar nueva validación y aceptación.
4. Si se mantienen las condiciones, generar la orden y conservar los datos históricos.
5. Finalizar el carrito y permitir iniciar otro conforme al ciclo que se defina.

* Un carrito vacío no puede convertirse en orden.
* La confirmación se vincula al usuario y al carrito y debe ser idempotente: los reintentos no generan órdenes duplicadas.
* Cada ítem histórico conserva identificador del producto, nombre al comprar, precio unitario utilizado, cantidad y subtotal. La orden conserva propietario, fecha, estado y total.
* La orden es un registro histórico que no se modifica una vez confirmado, dentro del alcance del MVP.
* El identificador de preview, almacenamiento, vencimiento, estados, mecanismo de idempotencia y control de concurrencia quedan pendientes de diseño.

### Consulta de órdenes — contratos pendientes

El historial y el detalle se obtienen de los datos históricos de Order, sin depender del catálogo actual. Los cambios posteriores de nombre, precio o existencia de productos no alteran la compra registrada.

Se conservan las rutas iniciales y las reglas de acceso indicadas en el catálogo. Filtros, paginación, parámetros y respuestas se definirán al desarrollar cada operación.

---
## 6. Dependencias e Integraciones

* **Tecnologías acordadas:** Java 21, Spring Boot, Maven, Spring Web MVC, Spring JDBC y MySQL. Order utiliza repositorios SQL explícitos mediante las herramientas JDBC de Spring; no JPA para su persistencia.
* **Arquitectura interna:** Controller recibe HTTP y la identidad autenticada; Service coordina el caso de uso y aplica reglas; Repository ejecuta SQL; Mapper transforma modelos en respuestas. ProductClient encapsula la integración HTTP con Product. No se fija todavía la firma final de todos los métodos.
* **Despliegue:** Dockerfile de Order y Docker Compose del proyecto. El servicio se configura en el puerto 8082 y utiliza los nombres de los servicios de Compose para conectarse dentro de la red Docker.
* **Configuración:** `SPRING_DATASOURCE_URL`, `ORDER_DB_USERNAME` y `ORDER_DB_PASSWORD` se relacionan con `spring.datasource.*` en `application.yaml`. Se acordó utilizar `dev` para las bases de desarrollo, conservando la propiedad de datos de cada servicio.
* **Auth:** emite el JWT. Order reutiliza su mecanismo de validación e interpreta identidad y roles. No consulta la base de Auth ni implementa login nuevamente. La seguridad propia de Order aún debe integrarse; no se presenta como terminada.
* **Product:** comunicación síncrona HTTP REST, sin acceso directo a su base. Endpoint de referencia: `GET /api/productos/buscar/id/{idProducto}`. Devuelve datos necesarios para validar existencia, nombre, precio, cantidad y estado según su contrato.
* **Dirección de Product:** `PRODUCT_SERVICE_URL` se proporciona desde Compose y se vincula a `clients.product.base-url`. ProductClient debe leer esa misma propiedad y combinarla con la ruta completa. Definir una propiedad no realiza la consulta automáticamente.
* **Errores de integración:** distinguir producto inexistente de errores de permisos, fallas de red y errores de Product. No traducir cualquier respuesta 4xx a producto inexistente. Los tiempos de espera y su traducción HTTP quedan pendientes de implementar.
* **Módulos compartidos:** `commons` se utiliza actualmente para logging. Se planteó compartir excepciones, respuesta de error y manejador global; su incorporación no se considera implementada ni su contrato cerrado.
* **Manejo de excepciones:** las reglas se rechazan desde la capa correspondiente y el manejador HTTP devuelve una respuesta consistente. Los fallos de autenticación en filtros requieren tratamiento en la configuración de seguridad. Las clases definitivas y el formato común se cerrarán al desarrollar esa parte.
* **Inventario:** se conserva la necesidad inicial de definir la modificación de stock al confirmar, pero sin contrato acordado no se promete reserva, descuento atómico ni ausencia de sobreventa.



