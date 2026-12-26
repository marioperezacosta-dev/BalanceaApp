# BalanceaApp

[![CI](https://github.com/marioperezacosta-dev/BalanceaApp/actions/workflows/ci.yml/badge.svg)](https://github.com/marioperezacosta-dev/BalanceaApp/actions/workflows/ci.yml)

**Demo:** https://balanceaapp.onrender.com (datos de ejemplo; fuera de horario laboral puede tardar hasta 2 min en arrancar)

Aplicación web de gestión para un negocio de comidas: control de **artículos y lotes con caducidad**, **platos y elaboraciones**, **trazabilidad** y **contabilidad** (plan de cuentas, libro diario, mayor, balances e IVA).

Desarrollada para un cliente real con Spring Boot y arquitectura por capas.

La interfaz está inspirada en los programas de gestión clásicos (menús, barra de botones y tablas densas).

![Trazabilidad de platos y lotes en BalanceaApp](https://marioperezacosta-dev.github.io/img/balanceaapp.webp)


## Funcionalidades

### Inventario
- Alta, edición y borrado de artículos (código, nombre, unidad, precio de coste).
- Entradas de stock por lotes con fecha de caducidad.
- Salidas automáticas por **caducidad más próxima** (FEFO).
- Edición y borrado de lotes.

### Platos y elaboraciones
- Gestión de platos con sus ingredientes y cantidades.
- Registro de elaboraciones y consulta de trazabilidad de lotes (incluye cambio de lote).

### Contabilidad
- Plan de cuentas editable (se precarga un conjunto básico del Plan General Contable).
- Libro diario con alta, edición y borrado de asientos.
- Libro mayor, balance de sumas y saldos, situación y resultados.
- Control de IVA y facturas.

## Tecnologías

| Tecnología | Uso |
|---|---|
| Java 17 | Lenguaje |
| Spring Boot 3.5 | Framework (Web, Data JPA) |
| JPA / Hibernate | Persistencia |
| Thymeleaf | Vistas del servidor |
| H2 (modo archivo) | Base de datos, sin instalación |
| Lombok | Reducción de código repetitivo |
| Maven | Gestión de dependencias y build |

## Arquitectura

```
controllers/   Web (Thymeleaf) y API REST
services/      Lógica de negocio (lotes, artículos, platos, trazabilidad, contabilidad)
repositories/  Acceso a datos (Spring Data JPA)
model/         Entidades JPA
dto/           Objetos de transferencia
```

## Cómo ejecutar

**Requisito:** JDK 17 o superior.

```bash
./mvnw spring-boot:run        # Linux / macOS
mvnw.cmd spring-boot:run      # Windows
```

Abre http://localhost:8080. La base de datos se crea en `./data/` al arrancar y las cuentas iniciales se cargan la primera vez.

### Modo demo (datos de ejemplo)

Con el perfil `demo` la app usa una base de datos en memoria y carga datos ficticios: artículos con lotes y caducidades, platos con su receta, elaboraciones con trazabilidad y asientos contables.

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=demo
```

### Con Docker

Desde la raíz del repositorio:

```bash
docker build -t balanceaapp .
docker run -p 8080:8080 balanceaapp
```

La imagen arranca con el perfil `demo`. Es la misma configuración que usa la demo publicada en Render (`render.yaml`).

## Tests

Tests unitarios con JUnit 5, Mockito y AssertJ sobre la lógica de negocio:

- **Lotes:** salida por caducidad más próxima (FEFO), stock insuficiente y entradas en lotes existentes.
- **Contabilidad:** asientos que cuadran, cuentas inexistentes, importes con coma decimal e IVA en asientos rápidos.

```bash
./mvnw test
```

Se ejecutan automáticamente en cada push con GitHub Actions.

## API REST

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/articulos` | Crear artículo |
| GET | `/api/articulos` | Listar artículos |
| GET | `/api/articulos/{id}` | Consultar artículo |
| POST | `/api/articulos/{articuloId}/lotes` | Registrar entrada de lote |
| GET | `/api/articulos/{articuloId}/lotes` | Listar lotes de un artículo |

## Mejoras previstas

- Autenticación con Spring Security.
- Migración a PostgreSQL.

## Autor

**Mario Pérez Acosta** · [GitHub](https://github.com/marioperezacosta-dev) · [LinkedIn](https://www.linkedin.com/in/mario-perez-acosta-0271153a0/)
