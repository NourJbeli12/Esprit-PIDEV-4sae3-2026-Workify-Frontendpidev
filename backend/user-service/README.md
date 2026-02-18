# Workify User Service (Keycloak)

Microservice for **gestion des utilisateurs**: profile CRUD, profile picture, competences. Authentication is delegated to **Keycloak**; this service validates the JWT and stores/returns profile data.

## Prerequisites

- Java 17+
- Maven
- PostgreSQL (database `workify_users`)
- Keycloak 24+ (realm `workify`)

## Keycloak setup

1. **Create realm** `workify` (or set `spring.security.oauth2.resourceserver.jwt.issuer-uri` to your realm URL).

2. **Create client** (e.g. `workify-frontend`):
   - Client ID: `workify-frontend`
   - Client authentication: **OFF** (public)
   - Access type: **public**
   - Valid redirect URIs: `http://localhost:4200/*`, `http://localhost:4201/*`
   - Web origins: `http://localhost:4200`, `http://localhost:4201`
   - Save.

3. **Enable registration** (optional): Realm → Login → Registration allowed: **ON**.

4. **Realm roles** (optional, for mapping in User Service): Create roles e.g. `freelancer`, `client`, `admin`, `service_desk`, `partner`. Assign to users via Realm roles or Client roles.

5. **Get issuer URI**: `http://localhost:8180/realms/workify` (replace host/port if Keycloak runs elsewhere).

## Database

```sql
CREATE DATABASE workify_users;
CREATE USER workify WITH PASSWORD 'workify';
GRANT ALL PRIVILEGES ON DATABASE workify_users TO workify;
```

(JPA will create tables with `ddl-auto: update`.)

## Run

```bash
export KEYCLOAK_ISSUER_URI=http://localhost:8180/realms/workify
export DB_PASSWORD=workify
mvn spring-boot:run
```

Service runs on **8081**. Endpoints (all require Bearer JWT from Keycloak):

- `GET  /api/users/me` – get or create profile
- `PUT  /api/users/me` – update profile (firstName, lastName, phone, rib)
- `POST /api/users/me/avatar` – upload profile picture (multipart `file`)
- `GET  /api/users/me/avatar/{filename}` – serve profile image
- `POST /api/users/me/competences` – add competence (body: `{"name":"Java"}`)
- `DELETE /api/users/me/competences/{id}` – remove competence
