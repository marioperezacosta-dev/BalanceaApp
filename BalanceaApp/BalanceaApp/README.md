# Gestión de comidas

Artículos y lotes (entradas y salidas por caducidad más próxima) y contabilidad básica (plan de cuentas, libro diario y balance de sumas y saldos).

## Requisitos
- JDK 17 o superior (comprueba con `java -version`)
- Visual Studio Code con "Extension Pack for Java" y "Spring Boot Extension Pack"

## Ejecutar
1. Abre la carpeta `gestioncomidas` en VS Code (Archivo > Abrir carpeta).
2. Abre `GestioncomidasApplication.java` y pulsa "Run" encima del `main`.
   O desde el terminal de VS Code:
   - Windows: `mvnw.cmd spring-boot:run`
   - Linux/Mac: `./mvnw spring-boot:run`
3. Abre http://localhost:8080 en el navegador

La primera vez descarga Maven y las dependencias, puede tardar unos minutos.

## Endpoints
- POST /api/articulos
- GET  /api/articulos
- GET  /api/articulos/{id}
- POST /api/articulos/{articuloId}/lotes
- GET  /api/articulos/{articuloId}/lotes

Los datos se guardan en la carpeta `data/` (base de datos H2 en archivo).
