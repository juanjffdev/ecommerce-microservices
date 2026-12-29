--Creación de bases de datos
CREATE DATABASE IF NOT EXISTS order_db;
GRANT ALL ON order_db.* TO 'dev'@'%';

CREATE DATABASE IF NOT EXISTS cart_db;
GRANT ALL PRIVILEGES ON cart_db.* TO 'dev'@'%';

CREATE DATABASE IF NOT EXISTS db_curso_api;
GRANT ALL ON db_curso_api.* TO 'dev'@'%';


--TABLAS DE AUTH_DB
USE auth_db;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO users (name, email, password, role)
VALUES (
    'Juan Fernández',
    'admin@gmail.com',
    '$2a$10$OR6jnNehxOH/elIaDFHwOuCXGpMIL7Y8uxJKRbq9.2/i5eP2pRg6q',
    'ADMIN'
);

--TABLAS DE CART_DB
USE cart_db;

CREATE TABLE IF NOT EXISTS carts (
    cart_id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    );

CREATE TABLE IF NOT EXISTS cart_items (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    cart_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name VARCHAR(100) NOT NULL,
    unit_price DECIMAL NOT NULL,
    quantity INT NOT NULL
    );