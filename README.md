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

### Authentication

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/health` | Service status |
| POST | `/api/auth/register` | Register with an email or a phone number (or both) and a password. Returns a token |
| POST | `/api/auth/login` | Log in with `identifier` (email or phone) and `password`. Returns a token |
| POST | `/api/auth/change-password` | Change the password of the logged-in user |
| GET | `/api/auth/me` | Details of the logged-in user |

### Contacts

Each user can only see and change their own contacts. Requesting a contact that belongs to someone else returns `404`.

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/contacts?search=&page=0&size=10` | Paginated list sorted by last name, then first name. `search` matches first name, last name, or full name (case-insensitive). `size` is 1-100 |
| GET | `/api/contacts/{id}` | Details of one contact |
| POST | `/api/contacts` | Create a contact. Returns `201` with a `Location` header |
| PUT | `/api/contacts/{id}` | Replace a contact, including its emails and phone numbers |
| DELETE | `/api/contacts/{id}` | Delete a contact. Returns `204` |

Contact body:

```json
{
  "firstName": "Ali",
  "lastName": "Khan",
  "title": "Engineer",
  "emails": [{ "address": "ali@example.com", "label": "WORK" }],
  "phones": [{ "number": "+923001234567", "label": "PERSONAL" }]
}
```

- `firstName` and `lastName` are required; `title` is optional
- Email labels: `WORK`, `PERSONAL`, `OTHER`. Phone labels: `WORK`, `HOME`, `PERSONAL`, `OTHER`
- At most 10 emails and 10 phone numbers per contact

### Errors

Errors are returned as JSON with `timestamp`, `status`, `error`, `message` and `fieldErrors`.