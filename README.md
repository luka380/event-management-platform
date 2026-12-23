# Event Booker

A web application for publishing events. Visitors browse and search events, sign up, comment and react.
Event creators manage their own events and the categories. Administrators manage everything, including users.

It began as a university exam project and was later completed and hardened.

![Home page with the newest events and the most reacted ones](docs/screenshots/home.png)

| Event page | Editing an event |
|---|---|
| ![Event page with details, reactions, comments and sign-up](docs/screenshots/event.png) | ![Form for editing an event](docs/screenshots/edit-event.png) |

| Users | On a phone |
|---|---|
| ![List of users with their roles and status](docs/screenshots/users.png) | ![Home page, event page and event management on a phone](docs/screenshots/phone.png) |

The interface is in English and Serbian. The names, events and comments in the pictures are invented demo data.

## Features

**Visitors**, without an account:

- newest events, most visited events of the last 7, 30 or 60 days, and the events with the most reactions
- search by text, category and tag, with addresses that can be shared
- English, or Serbian for browsers in a language close to it, and changed with one click. What users write, and the
  demo data, is not translated
- event pages with similar events, views, likes and dislikes, counted once per visitor
- comments, which can also be liked and disliked. A mark shows whether one comes from the organizer, another
  registered user or a guest, because guests can use any name
- sign-up by email, up to the capacity of the event

**Event creators**:

- create, change and delete their own events, and see who signed up for them
- remove comments from their own events
- manage categories; a category that has events cannot be deleted

**Administrators**:

- everything above, for all events
- create, change, activate, deactivate and delete users

## Technology

| Part | Built with |
|---|---|
| `Back/` | Java 21, Jakarta EE 11 (REST, CDI, JPA, Bean Validation) on WildFly 42, Hibernate, Flyway |
| `Front/` | React 19, TypeScript, React Router, Tailwind CSS, Vite; served by nginx |
| Storage | PostgreSQL 18 for all data, Redis 8.2 for cached counters and the login limit |

The browser talks only to nginx, which serves the site and passes `/api` on to WildFly. The database, Redis
and WildFly are not reachable from outside the Docker network.

## Running it

You need Docker with Compose. Nothing else has to be installed.

1. Create the settings file and fill in the required values. The comments in it say how to generate them.

   ```bash
   cp .env.example .env
   ```

   To look around with invented content, also set `DEMO_DATA=true` and a `DEMO_PASSWORD`.

2. Start everything. The first time takes a few minutes.

   ```bash
   docker compose up --build --wait
   ```

3. Open <http://localhost:8088> and log in with `ADMIN_EMAIL` and `ADMIN_PASSWORD`. With demo data you can also log in
   as the event creators `ana@example.com` and `marko@example.com`, with `DEMO_PASSWORD`.

`docker compose down` stops the application. With `-v` it also deletes the data.

## Configuration

Docker Compose reads these from `.env` and refuses to start while a required one is empty.

| Variable | Required | Purpose |
|---|---|---|
| `POSTGRES_PASSWORD` | yes | Password of the database, set when the database is first created |
| `REDIS_PASSWORD` | yes | Password of Redis |
| `JWT_SECRET` | yes | Signs the cookies, at least 32 characters. Changing it logs everybody out |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | yes | The administrator to create or restore when none can log in, see below. Ignored otherwise |
| `DEMO_DATA` | no, `false` | `true` adds invented content, but only to an empty database |
| `DEMO_PASSWORD` | with demo data | Password of the demo users |
| `COOKIE_SECURE` | no, `true` | `false` allows logging in over plain HTTP. Only for trying it out |
| `WEB_ADDRESS`, `WEB_PORT` | no, `127.0.0.1` and `8088` | Where the site is available |
| `EVENT_TIME_ZONE` | no, `Europe/Belgrade` | Time zone in which the start of events is given |

Passwords of users need at least 10 characters and at most 72 bytes.

**No administrator can log in?** Restart the backend. When there is no active administrator with a password, the account
with `ADMIN_EMAIL` becomes one with `ADMIN_PASSWORD`, even if it was inactive or had another role. If there is no such
account, it is created. The application cannot know that somebody forgot a password. If that happens to the only
administrator, deactivate the account first, and restart after it:

```bash
docker compose exec db psql -U events -d events -c "UPDATE baseuser SET userstatus = 'INACTIVE' WHERE usertype = 'ADMIN'"
docker compose restart backend
```

## Security

- Passwords are hashed with bcrypt. After 5 failed logins for an account, or 30 from one address, further attempts
  are refused for 15 minutes.
- Logins last one day and are kept in a signed cookie that scripts cannot read. Deactivating a user or changing their
  password ends their logins at once.
- The server checks role and ownership for every request. An endpoint without a declared role is closed.
- Text from users is always shown as text, and a content security policy blocks foreign scripts.

## Development

The frontend with live reload, using the API of the running containers (Node 24):

```bash
cd Front
npm ci
npm run dev
```

After changing the backend, rebuild it with `docker compose up --build --wait backend`.

The database schema is in `Back/src/main/resources/db/migration`. Flyway applies new files at the next start.

### Upgrading a database of the first version

Back up the database, then point the application at it. The first start upgrades the schema and replaces the old
password hashes, so every account is protected right away and existing passwords keep working, also those longer than the
limit for new ones. Three things may need attention afterwards:

- **Accounts whose addresses differ only in case**, such as `Ana@example.com` and `ana@example.com`. The oldest one that
  can be used keeps the address. The others keep their password, role and events, but log in with an address like
  `duplicate-7-ana@example.com`, where 7 is the number of the account. The backend logs a warning with these addresses
  at every start until an administrator gives each account another address, or deletes it, under Manage > Users.
- **Accounts that accepted any password** because of a mistake in the first version. They cannot log in until an
  administrator sets a password. If no other administrator is left, `ADMIN_EMAIL` applies as described above.
- **Older comments** are all marked as written by guests, because the first version did not record who wrote them.

Categories whose names differ only in case become one, with the events of all. Sign-ups without a readable email address
are removed.

## Tests

| Command | What it covers |
|---|---|
| `cd Back && mvn verify` | 39 unit tests and 55 integration tests. The latter run the real WildFly image against a throwaway PostgreSQL and Redis. Needs Java 21, Maven 3.9 and Docker |
| `cd Front && npm test` | 54 component tests, including that both languages are complete |
| `cd Front && npm run lint` | Lint rules, including those for React hooks |
| `cd Front && npm run test:e2e` | 16 browser tests, each at desktop and phone width. They need the running application and its `.env`, and leave test events and users in it. Run `npx playwright install chromium` once before |

GitHub Actions runs all of them.

The browser tests also try wrong passwords, so a third run within 15 minutes meets the login limit and fails with
`TOO_MANY_ATTEMPTS`. `docker compose restart redis` clears the counters.

## Limits

- There is no HTTPS and no backup. For public use, put a proxy with a certificate in front and leave `COOKIE_SECURE` on.
  The login limit per address then sees only the proxy, unless nginx is told to trust it.
- Visitors are recognised by a cookie, so clearing it lets somebody count twice.
- Email addresses are not verified and no email is sent. Somebody can sign up with an address that is not theirs, and
  forgotten passwords are reset by an administrator.
- Comments are open to everybody, without a limit on how many one visitor can post.
- Five wrong passwords lock an account for everybody, including its owner, until the 15 minutes are over.
- The browser draws the calendar for the start of an event, in its own language and not in the one chosen on the site.
