# Contact Management System

Cohort 10 - JAVA Fullstack (Java + ReactJS) assignment for Muhammad Talha.

## Tech stack

- Backend: Java 21, Spring Boot, Spring Data JPA, Spring Security (JWT), SQL Server, SLF4J/Logback, JUnit 5, Mockito
- Frontend: React 19, React Router, Vite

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

## Logging

Logging uses SLF4J with Logback, configured in `Backend/src/main/resources/logback-spring.xml`.

- Output goes to the console and to `Backend/logs/contact-management.log`
- The log file rolls daily and when it reaches 10 MB. Rolled files are compressed, kept for 14 days, and capped at 200 MB in total. Logback's rolling policy deletes old files on its own, so do not remove rolled files by hand while the application is running. If the rolling policy is ever changed or removed, existing archives need manual cleanup
- Set the `LOG_DIR` environment variable to write the logs somewhere else
- Application code logs at `INFO`; Hibernate and Spring Security are reduced to `WARN`

### What is and is not logged

- Validation failures log field names and fixed messages, not the submitted values
- Malformed request bodies log only exception class names, because the parser's message can contain the rejected value
- Authentication events log fixed messages (for example "Failed login attempt"), and successful operations log user and contact ids. The application code never logs passwords or tokens
- **Unexpected server errors (HTTP 500) are the exception:** the full exception, including its message and stack trace, is logged so that the problem can be diagnosed. These messages come from libraries and are not sanitized, so depending on the error they could contain data that was being processed when it happened

### Protecting the log files

Treat the log files as sensitive operational data. Restrict read access to the operators and the service account, keep the `logs/` folder out of Git (it is gitignored), and do not forward the logs to shared collectors without access controls. Retention is limited to 14 days by the rolling policy above.

## Tests

The tests are unit tests (JUnit 5 and Mockito). They need no database and no JWT secret. From `Backend/`:

- Linux/macOS: `./mvnw test`
- Windows (CMD or PowerShell): `.\mvnw.cmd test`

What is covered:

- `AuthService`: registration (email or phone, normalization, duplicates, password length limit), login, change password
- `ContactService`: pagination limits, search escaping, create, update, delete, and the per-user ownership rule
- `JwtService`: token contents, lifetime and signature
- `GlobalExceptionHandler`: every error mapping, and that the content of a malformed request body is not written to the logs
- `AuthController` and `ContactController`: request validation, status codes and JSON error bodies, using MockMvc

## Frontend

The React app (built with Vite) lives in `Frontend/`. Start the backend first, because the app talks to it through the `/api` proxy.

### Screens and routes

| Route | Screen | Access |
|---|---|---|
| `/login` | Sign in with email or phone and password | Public |
| `/register` | Create an account with an email, a phone number, or both | Public |
| `/contacts` | Your contacts: list, search, add, edit, delete and details | Signed-in users only |

Any other URL redirects to `/contacts`. Signed-out users are sent to `/login` and returned to the page they asked for after signing in.

### Contacts screen

- **List:** contacts appear as cards sorted by last name, each showing the primary email and phone number with their labels, and "+N more" when there are others
- **Search:** one search box that matches first name, last name or full name. It waits 300 ms after typing, and returns to the first page
- **Pagination:** 10, 20 or 50 contacts per page, with a "Showing X-Y of N" summary
- **New contact and edit:** a modal form with first name, last name and an optional title, plus any number (up to 10 each) of labeled email addresses (Work, Personal, Other) and phone numbers (Work, Home, Personal, Other). Blank rows are ignored. Validation mirrors the backend rules, and errors returned by the backend are shown as well
- **Details:** clicking a card opens all of the contact's emails and phone numbers (as `mailto:` and `tel:` links) and the dates it was added and updated
- **Delete:** asks for confirmation first and permanently removes the contact together with its emails and phone numbers
- **States:** loading placeholders, an empty state for a new account, a "no results" state for searches, and an error message with a retry button
- **Accessibility:** dialogs use the native `<dialog>` element (focus stays inside, Escape closes). The form dialog does not close when the backdrop is clicked, so typed data is not lost by accident. Cards can be opened and edited with the keyboard


### Session handling

- After login or registration the backend returns a JWT. The app keeps it in `sessionStorage` and sends it as a `Bearer` token with every API request
- The session survives a page refresh and ends when the tab is closed or the user signs out
- An expired token is ignored at startup, and a `401` response to an authenticated request ends the session
- Forms validate input on the client for quick feedback. The backend remains the source of truth, and its field errors are shown next to the matching inputs

### Security notes

- `sessionStorage` can be read by scripts running on the page, so an XSS vulnerability would expose the token. User data is rendered through React, which escapes it, and the app does not use `dangerouslySetInnerHTML`
- Keeping the token in an HttpOnly cookie would remove that exposure, but it needs CSRF protection and backend changes, so it is not part of this version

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