# Contact Management System

Cohort 10 - JAVA Fullstack (Java + ReactJS) assignment for Muhammad Talha.

## Tech stack

- Backend: Java 21, Spring Boot, Spring Data JPA, SQL Server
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
   ```

3. From `Backend/`, start the application:

   - Linux/macOS: `./mvnw spring-boot:run`
   - Windows (CMD or PowerShell): `.\mvnw.cmd spring-boot:run`

   The API runs on http://localhost:8080 by default.

### Frontend

From `Frontend/`, run `npm install` then `npm run dev`. Open the URL printed by Vite in the terminal (http://localhost:5173 by default; Vite picks another port if that one is busy). The app proxies `/api` requests to the backend.

### Health check

`GET /api/health` returns the service status.