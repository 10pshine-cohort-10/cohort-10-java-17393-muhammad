# Contact Management System

Cohort 10 - JAVA Fullstack (Java + ReactJS) assignment for Muhammad Talha.

## Tech stack

- Backend: Java 21, Spring Boot, Spring Data JPA, Spring Security (JWT), SQL Server
- Frontend: React, Vite

## Project structure

- `Backend/` - Spring Boot REST API
- `Frontend/` - React application

## Running locally

### Backend

1. Create a SQL Server database named `ContactManagementDB`.
2. Create `Backend/src/main/resources/application-local.properties` (gitignored) with:

   ```
   spring.datasource.username=<db user>
   spring.datasource.password=<db password>
   app.jwt.secret=<random string of at least 32 characters>
   ```

   A random secret can be generated with:
   `node -e "console.log(require('crypto').randomBytes(32).toString('hex'))"`

3. From `Backend/`, start the application:

   - Linux/macOS: `./mvnw spring-boot:run`
   - Windows (CMD or PowerShell): `.\mvnw.cmd spring-boot:run`

   The API runs on http://localhost:8080 by default. Tables are created automatically on startup.

### Frontend

From `Frontend/`, run `npm install` then `npm run dev`. Open the URL printed by Vite in the terminal (http://localhost:5173 by default; Vite picks another port if that one is busy). The app proxies `/api` requests to the backend.

## API

All endpoints except `/api/health`, `/api/auth/register` and `/api/auth/login` require the header `Authorization: Bearer <token>`.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Service status |
| POST | `/api/auth/register` | Register with an email or a phone number (or both) and a password. Returns a token |
| POST | `/api/auth/login` | Log in with `identifier` (email or phone) and `password`. Returns a token |
| POST | `/api/auth/change-password` | Change the password of the logged-in user |
| GET | `/api/auth/me` | Details of the logged-in user |

Errors are returned as JSON with `timestamp`, `status`, `error`, `message` and `fieldErrors`.