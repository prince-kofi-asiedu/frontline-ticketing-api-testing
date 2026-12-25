# Frontline Tickets: Events API

The events API for Frontline Tickets. It lists events and the ticket types on sale, and lets buyers
claim tickets.

## What this is

A layered Spring Boot API (Spring Boot 4.1, JDK 21) with controllers, services and repositories,
request and response DTOs with validation, and a global error handler. It stores data in memory.

- **Claims.** A buyer can claim a ticket. If the website retries the request, the buyer gets the
  same ticket back, not a second one.
- **Closing sales.** Sales of a ticket type stop when its tickets run out or the event starts. Start
  times are local times in one zone for the whole deployment. The `tickets.time-zone` property sets
  it, and the default is Ghana (`Africa/Accra`).
- **Links.** Responses tell the client where it can go next. See
  [Links in responses](#links-in-responses).

[`APIDesignNote.MD`](APIDesignNote.MD) has the full contract for claims.

## Running it

You need JDK 21. The Maven wrapper (`mvnw`, or `mvnw.cmd` on Windows) downloads Maven 3.9.16
on the first run.

```bash
./mvnw spring-boot:run   # starts the API on http://localhost:8080
./mvnw test              # runs the tests
./mvnw verify            # runs the tests and checks their coverage
```

`./mvnw verify` fails if the tests cover less than 100% of the instructions or branches. The
coverage report is at `target/site/jacoco/index.html`.

All three commands check the code against `checkstyle.xml` first. A violation stops the build.

To run the tests in Docker, the same way GitHub Actions does:

```bash
docker build -t frontline-tests .
docker run --name suite frontline-tests
docker cp suite:/suite/target/allure-report ./allure-report   # open allure-report/index.html
docker rm suite
```

GitHub Actions runs this on every push and saves the results as the `test-results` artifact. The
latest report for `main` is at
https://prince-kofi-asiedu.github.io/frontline-ticketing-api-testing/.
See [Pipeline](TESTPLAN.md#pipeline) in the test plan.

When the API is running, its description is at `http://localhost:8080/swagger-ui.html`.

## Sample data

The API starts with two events:

| Event | Starts | Ticket types |
| --- | --- | --- |
| 1: Highlife Night, Accra Arena | 19 December 2026, 20:00 | 1: General admission, 150.00, 500 places<br>2: Early bird, 100.00, 50 places |
| 2: Tech in Kumasi, Kumasi City Hall | 23 January 2027, 09:00 | 3: Conference pass, 300.00, 5 places |

A new claim for an event that has started gets `409 Conflict`. If both events have started, add an
event and a ticket type before you try a claim. `APIDesignNote.MD` has an
[example claim request](APIDesignNote.MD#the-endpoints).

## Endpoints

| Method | Path | What it does |
| --- | --- | --- |
| GET | `/api/events` | List the events |
| GET | `/api/events/{id}` | Fetch one event |
| POST | `/api/events` | Add an event |
| PUT | `/api/events/{id}` | Change an event |
| DELETE | `/api/events/{id}` | Remove an event |
| GET | `/api/events/{eventId}/ticket-types` | List an event's ticket types |
| GET | `/api/events/{eventId}/ticket-types/{id}` | Fetch one ticket type |
| POST | `/api/events/{eventId}/ticket-types` | Add a ticket type |
| PUT | `/api/events/{eventId}/ticket-types/{id}` | Change a ticket type |
| DELETE | `/api/events/{eventId}/ticket-types/{id}` | Remove a ticket type |
| POST | `/api/events/{eventId}/claims` | Claim one ticket. Needs an `Idempotency-Key` header |
| GET | `/api/events/{eventId}/claims` | List an event's claims |
| GET | `/api/events/{eventId}/claims/{id}` | Fetch one claim |

The website depends on the event and ticket type endpoints. The tests describe how every endpoint
behaves.

## Links in responses

Event, ticket type and claim responses have a `_links` field that tells the client where it can go
next.

| Request | Links |
| --- | --- |
| `GET /api/events/{id}`, `POST /api/events`, `PUT /api/events/{id}` | `self`, `events` and `ticket-types`. Also `claim-ticket` if the event has not started and tickets are left |
| `GET /api/events` with `Accept: application/hal+json` | `self` for the list, and `self` for each event |
| `GET /api/events` without that header | None. It returns a plain array, as before |
| `GET /api/events/{eventId}/ticket-types/{id}`, and `POST` or `PUT` for a ticket type | `self`, `event` and `ticket-types`. Also `claim-ticket` if the event has not started and this ticket type has places left |
| `GET /api/events/{eventId}/ticket-types` with `Accept: application/hal+json` | `self` and `event` for the list. `self` for each ticket type, and `claim-ticket` if the event has not started and it has places left |
| `GET /api/events/{eventId}/ticket-types` without that header | None. It returns a plain array, as before |
| `GET /api/events/{eventId}/claims/{id}`, `POST /api/events/{eventId}/claims` | `self`. Also `claim-ticket` and `ticket-types` if the event has not started and tickets are left |
| `GET /api/events/{eventId}/claims` | `self` for the list, and `self` for each claim. Also `claim-ticket` and `ticket-types` for the list if the event has not started and tickets are left |

To use `claim-ticket`, send a POST request with an `Idempotency-Key` header. See
`APIDesignNote.MD`.

A single event or ticket type, and every claim response, has the content type `application/hal+json`
unless the client asks for `application/json`.

## Design rationale

This section gives the reasons for the main choices in the claim feature. `APIDesignNote.MD` has
the full contract.

### Why an idempotency key makes retries safe

The server cannot tell a retry from a second purchase by looking at the buyer's details. A buyer who
retries and a buyer who wants another ticket for a friend can send the same name, email address and
ticket type. If we refused repeated details, we would block the friend's ticket. Only the website
knows which case it is, so it sends an `Idempotency-Key` header: one key per purchase, and the same
key on every retry.

- **The key is required.** If it were optional, a website that forgot it would still create
  duplicate tickets.
- **The key is saved with the claim.** Claims are never deleted, so the server still recognises a
  late retry.
- **The key is checked first.** A buyer who got the last ticket and retries gets that ticket back,
  not "sold out".
- **One lock covers the key lookup, the capacity count and the save.** Two copies of a request that
  arrive together issue one ticket, and two buyers cannot both take the last place.
  `ClaimServiceConcurrencyTest` checks both cases.

### Why these status codes

Each code tells the website what to do next.

| Code | When | Why this code |
| --- | --- | --- |
| `201 Created` | A new ticket was issued | The request created a claim, and `Location` says where it is |
| `200 OK` | A retry | Nothing new was created. The body holds the first claim, so the website can show the ticket, and `Location` says where it is |
| `400 Bad Request` | The key is missing or blank, the body cannot be read, a field in the body is wrong, or an ID in the URI is not a number | The website must correct the request before it sends it again |
| `404 Not Found` | The event or ticket type does not exist | The existing endpoints already answer this way |
| `409 Conflict` | Sold out, or the event has started | The request is valid, but the current state of the event does not allow it |
| `422 Unprocessable Content` | The key was already used with different details | The website has a bug. If we returned the first claim, the buyer would see the wrong ticket |

A reused key does not get `409`, because the website must not tell that buyer "sold out".

### How the design takes on ticket tiers

The business plans to sell tiers such as standard and VIP, each with its own price and capacity. A
`TicketType` already has a name, a price and a capacity, so a tier is another ticket type. To add
one, send a request to the existing endpoint:

```http
POST /api/events/2/ticket-types
Content-Type: application/json

{"name": "VIP", "price": 450.00, "capacity": 20}
```

The claim feature needs no code change, for three reasons:

- **A claim names its ticket type by `ticketTypeId`.** No code checks for a particular tier name.
- **Capacity is counted for each ticket type.** VIP can sell out while standard tickets stay on sale.
- **A claim copies the ticket type's name and price when it is issued.** If someone later renames,
  reprices or removes a tier, earlier claims still show what the buyer was sold.

