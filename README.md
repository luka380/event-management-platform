# Event Management Platform

Web application for publishing events: categories, tags, comments, likes and dislikes, sign-ups with
limited capacity, and an admin area for events, categories and users. University exam project.

**Stack:** Jakarta EE (REST, CDI, JPA with Hibernate), PostgreSQL, Redis for view and reaction
counters, React 19, TypeScript, Tailwind CSS.

> **Status:** work in progress. The frontend is missing its `index.html`, so it does not start yet,
> and passwords still use a weak hash. Do not deploy this version.

## Backend setup

You need Java 21, Maven 3.9 and WildFly 42, which supports Jakarta EE 11.

1. Start PostgreSQL 18, and Redis 8.2 on `localhost:6379`. **Use a separate Redis instance:** the
   application clears it completely on startup.
2. In WildFly, create a datasource with the JNDI name `java:jboss/datasources/PostgresDS` that points
   to your database. The database user and password are stored there, not in this repository.
3. Set the variables below in the environment WildFly starts from.
4. Build and deploy `target/Ispitni_Projekat_F-1.0-SNAPSHOT.war`:

```bash
cd Back && mvn package
```

| Variable | Required | Purpose |
|---|---|---|
| `JWT_SECRET` | yes | Signs login tokens, at least 32 characters. Generate with `openssl rand -hex 32` |

Tables are created automatically on first start.

### First admin

Only an admin can create users, and the application does not create one itself. Add the first admin
in the database after the first start, with your own email and password:

```sql
WITH new_user AS (
  INSERT INTO baseuser (disc_type, userstatus, usertype)
  VALUES ('REGISTERED', 'ACTIVE', 'ADMIN') RETURNING id
)
INSERT INTO registereduser (id, email, firstname, lastname, password)
SELECT id, 'admin@example.com', 'First', 'Last',
       ('x' || left(encode(sha256(convert_to('your-password' || 'salty', 'UTF8')), 'hex'), 16))::bit(64)::bigint
FROM new_user;
```

The last expression is the hash the application uses, so keep `salty` as it is. Then log in with
`POST /auth/login`. An admin creates further users with `POST /users`.

## Tests

```bash
cd Back && mvn test
```
