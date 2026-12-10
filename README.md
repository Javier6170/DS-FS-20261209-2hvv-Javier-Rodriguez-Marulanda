# Retiro sin tarjeta — Banco Sabana

Corte vertical del flujo de retiro sin tarjeta: API reactiva, persistencia y pantalla de generación y consulta.

## Requisitos

- Java 21
- Node.js 22 y npm
- Chrome, para las pruebas del cliente

## Servidor

Desde `backend/`:

```bash
./mvnw spring-boot:run
```

En Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

La API queda en `http://localhost:8080`. Al iniciar carga las cuentas, las órdenes de ejemplo y 42.000 órdenes de la cuenta `8800091542`.

El reloj de demostración parte de `2026-12-15T15:00:00Z` y avanza con el tiempo transcurrido desde el arranque.

## Cliente

Desde `frontend/`:

```bash
npm install
npm start
```

Si `npm start` no reenvía el puerto, usar:

```bash
npx ng serve --port 4200
```

La pantalla queda en `http://localhost:4200` y reenvía `/v1` hacia la API. Los estilos usan Tailwind CSS, instalado con las dependencias del cliente.

La sesión simulada corresponde a `P-4101`. La pantalla muestra las cuentas con los últimos cuatro dígitos.

## Pruebas

Servidor, incluidas las pruebas de dominio, contrato, concurrencia y rendimiento:

```powershell
cd backend
.\mvnw.cmd test
```

Cliente, incluidas las pruebas del formulario y la revisión de accesibilidad con axe:

```powershell
cd frontend
npm test
```

La revisión de accesibilidad también puede ejecutarse sola:

```powershell
cd frontend
npm run test:a11y
```

## Llamadas de verificación

Listado de la cuenta de persona:

```http
GET /v1/retiros?cuenta=2310045581
X-Cliente-Id: P-4101
```

Listado paginado de la cuenta de empresa:

```http
GET /v1/retiros?cuenta=8800091542
X-Cliente-Id: E-7710
```

Creación:

```http
POST /v1/retiros
X-Cliente-Id: P-4101
Content-Type: application/json

{"cuenta":"2310045581","monto":1000000,"beneficiario":{"tipoDocumento":"CC","numeroDocumento":"1015998877"}}
```

## Documentos

- `DECISIONES.md`
- `INCIDENTE.md`
- `RIESGOS.md`
- `GUIA-EXTENSION.md`
