# Frontline Tickets API: test plan

**Frontline Tickets API test plan** · Version 1.2 · Last updated: 24 Dec 2026 · Owner: Frontline Tickets QA

## Introduction

Frontline Tickets sells event tickets through a website. The website calls this API for every
sale. The API lists events and their ticket types, and lets a buyer claim a ticket.

Two rules matter most:

- **Retry safety.** Each claim carries an `Idempotency-Key` header. If the website sends the same
  claim again with the same key, the buyer gets the first ticket back, not a second one.
- **Sold out.** When a ticket type has no places left, the API refuses the claim.

No automated tests run against the API today. The last untested change let a retried request
issue two tickets for one purchase. This plan describes the tests that run on every change and
fail if either rule breaks.

The contract under test is in these places:

- `APIDesignNote.MD`: the claim endpoints, their status codes, and what happens when a request
  arrives twice.
- `README.md`: the list of endpoints and the sample data.
- The OpenAPI description at `/swagger-ui.html` while the API is running.

## Scope and objectives

**In scope**

- Claims: claim a ticket, list an event's claims, read one claim.
- Events and ticket types: create, read, list, change and delete. The website uses them, and the
  claim tests need them to set up data.
- For each request: the status code, the `Location` header where there is one, the fields the
  contract promises, and the error body.

**Out of scope**

- The website.
- Logging in. The API has no login.
- Speed and load testing.
- Ticket tiers such as standard and VIP. They are not built yet.

**Testing is done when**

1. Every endpoint has at least one test that succeeds and one that fails as expected. The one
   exception is GET `/api/events`, which has no way to fail.
2. The retry and sold-out tests below pass.
3. GitHub Actions runs the tests with `./mvnw verify` in a Docker container on every push, and a
   failing test fails the build.
4. Each run produces an Allure report.

## Test approach

- **Where the tests are.** The tests are in `src/test/java/com/frontline/tickets/`. `ApiTest` is
  the parent of every test class. It starts the API and has the helpers that create events,
  ticket types and claims. `EventApiTest`, `TicketTypeApiTest` and `ClaimApiTest` test one group
  of endpoints each. `NotFoundTest` asks for things that do not exist. `InvalidInputTest` sends
  bodies that are not JSON and IDs that are not numbers. `LinksTest` checks the links in each
  response. `HalListTest` asks for the lists as HAL. `ClaimRetryTest` and `SoldOutTest` prove the
  two rules. `ResponseSchemaTest` checks responses against JSON schemas.
- **Shared settings.** `Specs` builds the shared request settings with `RequestSpecBuilder`: the
  port and the JSON content type. It also builds the expected responses with
  `ResponseSpecBuilder`. `Specs.event`, `Specs.ticketType` and `Specs.claim` check the status
  code, the `Content-Type` header (`application/hal+json`), the body's schema and its `self` link
  in one step. `Specs.plainList` and `Specs.halList` do the same for lists, and `Specs.error`
  checks an error's status code, `Content-Type` (`application/json`) and schema. Tests name a
  status with Spring's `HttpStatus`, such as `HttpStatus.NOT_FOUND`. `Endpoints` has every path.
- **Test data.** The tests type no names, prices, IDs or messages. `TestData` reads them from
  `src/test/resources/test-data.properties`. To change a value, such as the buyer's name or the
  number of requests sent at the same moment, edit that file.
- **Data-driven tests.** When one test runs with different inputs, the inputs are rows in a CSV
  file in `src/test/resources/data/`. Each row runs as its own test, and its first column is the
  test case ID. To add a case, add a row. JUnit 5, Spring Boot test support and REST Assured were
  already in `pom.xml`. The suite added one test dependency, REST Assured's
  `json-schema-validator` 6.0.1, for the schema checks.
- **Test through HTTP.** Each test class uses `@SpringBootTest` with a random port. That starts
  the real API on a free port, and the test sends real HTTP requests to it with REST Assured, as
  the website does. The tests never change the API's code.
- **Three kinds of test.** A *positive* test checks that a correct request works. A *negative* test
  checks that a wrong request is refused with the right error. An *edge* test checks a limit, such
  as the last place in a ticket type.
- **Each test makes its own data.** The API keeps its data in memory, and the sample events may
  already have started. So each test creates its own event, starting one year in the future, and
  its own ticket type. Tests do not depend on each other.
- **Check the promised fields, not the whole response.** A test checks the status code, the
  headers the contract promises, the body's schema, and each field the contract promises, one by
  one. It never compares the whole response body. When ticket
  tiers add new fields, these tests keep passing.
- **Error responses.** Every error test also checks that the body matches the error schema. The
  body must have `timestamp`, `status`, `error`, `message` and `fields`.
- **Schema checks.** A JSON schema describes the shape of one kind of response. It lists the
  required fields and their types. The schemas are in `src/test/resources/schemas/`, and the
  tests check them with `matchesJsonSchemaInClasspath`. No schema forbids extra fields, so new
  fields such as ticket tiers do not break them. The claim schema does forbid `buyerEmail` and
  `idempotencyKey`, because anyone can read a claim.
- **Which contract.** The OpenAPI document the API serves at `/v3/api-docs` gives the field names
  and types. It does not list the status codes, the error body or the links, so those come from
  `README.md` and `APIDesignNote.MD`. The schemas combine both sources. The tests do not validate
  against `/v3/api-docs` directly, for the reasons in "Known contract gaps".

## Endpoints

| Method | Path | Test cases |
| --- | --- | --- |
| POST | `/api/events/{eventId}/claims` | TC-API-001 to TC-API-010, TC-API-027 to TC-API-034, TC-API-045, TC-API-050, TC-API-055, TC-API-062, TC-API-063 |
| GET | `/api/events/{eventId}/claims` | TC-API-011, TC-API-035, TC-API-046, TC-API-056 |
| GET | `/api/events/{eventId}/claims/{id}` | TC-API-012, TC-API-013, TC-API-051, TC-API-056, TC-API-059 |
| POST | `/api/events` | TC-API-014, TC-API-015, TC-API-042, TC-API-055 |
| GET | `/api/events` | TC-API-016, TC-API-043, TC-API-060 |
| GET | `/api/events/{id}` | TC-API-017, TC-API-018, TC-API-047, TC-API-048, TC-API-051, TC-API-052, TC-API-056 |
| PUT | `/api/events/{id}` | TC-API-019, TC-API-036, TC-API-053, TC-API-055, TC-API-056 |
| DELETE | `/api/events/{id}` | TC-API-020, TC-API-037, TC-API-056 |
| POST | `/api/events/{eventId}/ticket-types` | TC-API-021, TC-API-022, TC-API-055, TC-API-056, TC-API-057 |
| GET | `/api/events/{eventId}/ticket-types` | TC-API-023, TC-API-038, TC-API-056, TC-API-061 |
| GET | `/api/events/{eventId}/ticket-types/{id}` | TC-API-024, TC-API-039, TC-API-044, TC-API-049, TC-API-051, TC-API-052, TC-API-056, TC-API-058 |
| PUT | `/api/events/{eventId}/ticket-types/{id}` | TC-API-025, TC-API-040, TC-API-054, TC-API-055, TC-API-056 |
| DELETE | `/api/events/{eventId}/ticket-types/{id}` | TC-API-026, TC-API-041, TC-API-056 |

## Test cases

`E` is an event the test creates. `T` is a ticket type the test creates for `E`. `K1` and `K2` are
two different idempotency keys.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-001 | POST `/api/events/{E}/claims` | Claim a ticket | Positive | T has 2 places | Key K1, ticket type T, buyer Ama Mensah, ama@example.com | **201 Created**. `Location` points to the new claim. Body has `id`, `eventId`, `ticketTypeId`, `ticketTypeName`, `price`, `buyerName`, `claimedAt`. No `buyerEmail` or `idempotencyKey` |
| TC-API-002 | POST `/api/events/{E}/claims` | Send the same claim again | Positive | K1 already claimed a ticket | Key K1, same body | **200 OK** with the same `id` as the first claim. Event E still has 1 claim |
| TC-API-003 | POST `/api/events/{E}/claims` | Send the same claim again after the tickets sell out | Edge | K1 claimed the last place in T | Key K1, same body | **200 OK** with the first claim, not 409 |
| TC-API-004 | POST `/api/events/{E}/claims` | Use the same key with a different buyer | Negative | K1 claimed a ticket for Ama Mensah | Key K1, buyer Kofi Boateng | **422 Unprocessable Content**. Event E still has 1 claim |
| TC-API-005 | POST `/api/events/{E}/claims` | Buy a second ticket with a new key | Positive | K1 claimed a ticket, T has 2 places | Key K2, same body | **201 Created** with a new `id`. Event E has 2 claims |
| TC-API-006 | POST `/api/events/{E}/claims` | Claim when the ticket type is sold out | Negative | T has 1 place, and K1 took it | Key K2 | **409 Conflict**, message "Ticket type {T} is sold out for event {E}". Event E still has 1 claim |
| TC-API-007 | POST `/api/events/{E}/claims` | Claim for an event that has started | Negative | E started one hour ago | Key K1 | **409 Conflict**, message "Event {E} has already started, so ticket sales are closed" |
| TC-API-008 | POST `/api/events/{E}/claims` | Claim without a key | Negative | T has places | No `Idempotency-Key` header | **400 Bad Request**, `fields.Idempotency-Key` is "is required" |
| TC-API-009 | POST `/api/events/{E}/claims` | Claim with an empty body | Negative | T has places | Key K1, body `{}` | **400 Bad Request**, `fields` names `ticketTypeId`, `buyerName` and `buyerEmail` |
| TC-API-010 | POST `/api/events/99999/claims` | Claim for an event that does not exist | Negative | No event 99999 | Key K1 | **404 Not Found**, message "Event 99999 not found" |
| TC-API-011 | GET `/api/events/{E}/claims` | List an event's claims | Positive | E has 2 claims | None | **200 OK**. `_embedded.claims` has 2 claims |
| TC-API-012 | GET `/api/events/{E}/claims/{id}` | Read one claim | Positive | E has a claim | Claim ID in the path | **200 OK** with the same fields as TC-API-001 |
| TC-API-013 | GET `/api/events/{E}/claims/99999` | Read a claim that does not exist | Negative | No claim 99999 | None | **404 Not Found**, message "Claim 99999 not found for event {E}" |
| TC-API-014 | POST `/api/events` | Create an event | Positive | None | `name`, `venue`, `startsAt` one year ahead | **201 Created**. Body has `id`, `name`, `venue`, `startsAt` |
| TC-API-015 | POST `/api/events` | Create an event without a name | Negative | None | `venue` and `startsAt` only | **400 Bad Request**, `fields` names `name` |
| TC-API-016 | GET `/api/events` | List events | Positive | E exists | None | **200 OK**. The list contains E |
| TC-API-017 | GET `/api/events/{E}` | Read an event | Positive | E exists | E in the path | **200 OK** with `id`, `name`, `venue`, `startsAt` |
| TC-API-018 | GET `/api/events/99999` | Read an event that does not exist | Negative | No event 99999 | None | **404 Not Found**, message "Event 99999 not found" |
| TC-API-019 | PUT `/api/events/{E}` | Change an event | Positive | E exists | New `name`, `venue`, `startsAt` | **200 OK** with the new values |
| TC-API-020 | DELETE `/api/events/{E}` | Delete an event | Positive | E exists | E in the path | **204 No Content**. A later GET returns 404 |
| TC-API-021 | POST `/api/events/{E}/ticket-types` | Create a ticket type | Positive | E exists | `name` VIP, `price` 450.00, `capacity` 20 | **201 Created** with `id`, `eventId`, `name`, `price`, `capacity` |
| TC-API-022 | POST `/api/events/{E}/ticket-types` | Create a ticket type with no places | Edge | E exists | `capacity` 0 | **400 Bad Request**, `fields` names `capacity` |
| TC-API-023 | GET `/api/events/{E}/ticket-types` | List an event's ticket types | Positive | T exists | None | **200 OK**. The list contains T |
| TC-API-024 | GET `/api/events/{E}/ticket-types/{T}` | Read a ticket type | Positive | T exists | T in the path | **200 OK** with `id`, `eventId`, `name`, `price`, `capacity` |
| TC-API-025 | PUT `/api/events/{E}/ticket-types/{T}` | Change a ticket type | Positive | T exists | New `name`, `price`, `capacity` | **200 OK** with the new values |
| TC-API-026 | DELETE `/api/events/{E}/ticket-types/{T}` | Delete a ticket type | Positive | T exists | T in the path | **204 No Content**. A later GET returns 404 |

### Requests that arrive at the same moment

A website can send a retry before the first request has finished. These two tests send many
requests at once to check that both rules still hold.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-027 | POST `/api/events/{E}/claims` | Send 10 copies of one claim at the same moment | Edge | T has 5 places | 10 requests, all with key K1 | One **201** and nine **200**, all with the same `id`. Event E has 1 claim |
| TC-API-028 | POST `/api/events/{E}/claims` | 10 buyers try to claim 5 places at the same moment | Edge | T has 5 places | 10 requests, each with its own key | Five **201** and five **409**. Event E has 5 claims |

### More cases from the design note

These cases come from `APIDesignNote.MD`. Each one checks a single status code or message.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-029 | POST `/api/events/{E}/claims` | Claim with a blank key | Negative | T has places | `Idempotency-Key` is three spaces | **400 Bad Request**, `fields.Idempotency-Key` is "must not be blank" |
| TC-API-030 | POST `/api/events/{E}/claims` | Claim a ticket type that does not exist | Negative | No ticket type 99999 | Key K1, ticket type 99999 | **404 Not Found**, message "Ticket type 99999 not found for event {E}" |
| TC-API-031 | POST `/api/events/{E2}/claims` | Use the same key for a different event | Negative | K1 claimed a ticket for event E. E2 is a second event | Key K1, same body | **422 Unprocessable Content**. E2 has no claims |
| TC-API-062 | POST `/api/events/{E}/claims` | Use the same key with a different ticket type | Negative | K1 claimed a ticket of type T. E has a second ticket type T2 | Key K1, ticket type T2 | **422 Unprocessable Content**. Event E still has 1 claim |
| TC-API-063 | POST `/api/events/{E}/claims` | Use the same key with a different email | Negative | K1 claimed a ticket for ama@example.com | Key K1, email kofi@example.com | **422 Unprocessable Content**. Event E still has 1 claim |
| TC-API-032 | POST `/api/events/{E}/claims` | Send the same claim again after the event is deleted | Edge | K1 claimed a ticket, then E was deleted | Key K1, same body | **200 OK** with the first claim's `id` |
| TC-API-033 | POST `/api/events/{E}/claims` | Send the same claim again after the event has started | Edge | K1 claimed a ticket, then a PUT moved E's `startsAt` to one hour ago | Key K1, same body | **200 OK** with the first claim's `id`, not 409 |
| TC-API-034 | POST `/api/events/abc/claims` | Claim with an event ID that is not a number | Negative | None | Key K1 | **400 Bad Request**, `fields.eventId` is "has an invalid value" |

### Requests for things that do not exist

Each of these endpoints otherwise has only a test that succeeds.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-035 | GET `/api/events/99999/claims` | List claims for an event that does not exist | Negative | No event 99999 | None | **404 Not Found**, message "Event 99999 not found" |
| TC-API-036 | PUT `/api/events/99999` | Change an event that does not exist | Negative | No event 99999 | Valid `name`, `venue`, `startsAt` | **404 Not Found**, message "Event 99999 not found" |
| TC-API-037 | DELETE `/api/events/99999` | Delete an event that does not exist | Negative | No event 99999 | None | **404 Not Found**, message "Event 99999 not found" |
| TC-API-038 | GET `/api/events/99999/ticket-types` | List ticket types for an event that does not exist | Negative | No event 99999 | None | **404 Not Found**, message "Event 99999 not found" |
| TC-API-039 | GET `/api/events/{E}/ticket-types/99999` | Read a ticket type that does not exist | Negative | No ticket type 99999 | None | **404 Not Found**, message "Ticket type 99999 not found for event {E}" |
| TC-API-040 | PUT `/api/events/{E}/ticket-types/99999` | Change a ticket type that does not exist | Negative | No ticket type 99999 | Valid `name`, `price`, `capacity` | **404 Not Found**, message "Ticket type 99999 not found for event {E}" |
| TC-API-041 | DELETE `/api/events/{E}/ticket-types/99999` | Delete a ticket type that does not exist | Negative | No ticket type 99999 | None | **404 Not Found**, message "Ticket type 99999 not found for event {E}" |

### Cases that come from data files

These test cases run once for each row of a CSV file in `src/test/resources/data/`. The rows
after the first one in each file add cases that the tables above do not list.

| ID | File | Rows |
| --- | --- | --- |
| TC-API-009 | `invalid-claims.csv` | Empty body, an email that is not an email address, a blank buyer name |
| TC-API-015, TC-API-053 | `invalid-events.csv` | No name, a blank name, no venue, no start time. Once for POST and once for PUT |
| TC-API-022, TC-API-054 | `invalid-ticket-types.csv` | No places, a negative price, no name. Once for POST and once for PUT |
| TC-API-055 | `malformed-bodies.csv` | POST and PUT of an event and a ticket type, and POST of a claim |
| TC-API-056 | `non-numeric-ids.csv` | Every GET, PUT and DELETE path, and POST of a ticket type |
| TC-API-013, TC-API-039, TC-API-041 | `missing-under-event.csv` | One row each |
| TC-API-018, TC-API-035, TC-API-037, TC-API-038 | `missing-event.csv` | One row each |

TC-API-008 and TC-API-029 share one test. Its two rows are in the test code, with `@CsvSource`.

### Response schemas

Each of these tests sends one request and checks the response against one schema in
`src/test/resources/schemas/`. They are in `ResponseSchemaTest`.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-042 | POST `/api/events` | A new event matches the event schema | Positive | None | `name`, `venue`, `startsAt` one year ahead | **201 Created**. Body matches `event.json` |
| TC-API-043 | GET `/api/events` | The list of events matches the event list schema | Positive | E exists | None | **200 OK**. Body matches `event-list.json` |
| TC-API-044 | GET `/api/events/{E}/ticket-types/{T}` | A ticket type matches the ticket type schema | Positive | T exists | None | **200 OK**. Body matches `ticket-type.json` |
| TC-API-045 | POST `/api/events/{E}/claims` | A new claim matches the claim schema | Positive | T has places | Key K1 | **201 Created**. Body matches `claim.json` |
| TC-API-046 | GET `/api/events/{E}/claims` | The list of claims matches the claim list schema | Positive | E has a claim | None | **200 OK**. Body matches `claim-list.json` |
| TC-API-047 | GET `/api/events/99999` | An error matches the error schema | Negative | No event 99999 | None | **404 Not Found**. Body matches `error.json` |

### Links, wrong input and HAL lists

Every positive test above also checks the `Content-Type` header and that the body has a `self`
link. These cases check the other links, the inputs the tables above miss, and the HAL lists.

| ID | Endpoint | Test scenario | Type | Precondition | Request data | Expected result |
| --- | --- | --- | --- | --- | --- | --- |
| TC-API-048 | GET `/api/events/{E}` | An event on sale has every link | Positive | T has places | None | **200 OK**. Links `self`, `events`, `ticket-types` and `claim-ticket` |
| TC-API-049 | GET `/api/events/{E}/ticket-types/{T}` | A ticket type on sale has every link | Positive | T has places | None | **200 OK**. Links `self`, `event`, `ticket-types` and `claim-ticket` |
| TC-API-050 | POST `/api/events/{E}/claims` | A claim on an open sale has every link | Positive | T has places | Key K1 | **201 Created**. Links `self`, `claim-ticket` and `ticket-types` |
| TC-API-051 | GET event, ticket type and claim | Nothing offers `claim-ticket` after the last place is taken | Edge | T had 1 place, and K1 took it | None | **200 OK**. No `claim-ticket` link on E, T or the claim |
| TC-API-052 | GET event and ticket type | Nothing offers `claim-ticket` once the event has started | Edge | E started one hour ago | None | **200 OK**. No `claim-ticket` link on E or T |
| TC-API-053 | PUT `/api/events/{E}` | Change an event to invalid values | Negative | E exists | Rows of `invalid-events.csv` | **400 Bad Request**, `fields` names the wrong field |
| TC-API-054 | PUT `/api/events/{E}/ticket-types/{T}` | Change a ticket type to invalid values | Negative | T exists | Rows of `invalid-ticket-types.csv` | **400 Bad Request**, `fields` names the wrong field |
| TC-API-055 | Every POST and PUT | Send a body that is not JSON | Negative | E and T exist | `{not json` | **400 Bad Request**, message "Request body is missing or cannot be read", `fields` empty |
| TC-API-056 | Every path with an ID | Send an ID that is not a number | Negative | E exists | `abc` as the ID | **400 Bad Request**, `fields.{name}` is "has an invalid value" |
| TC-API-057 | POST `/api/events/99999/ticket-types` | Create a ticket type for an event that does not exist | Negative | No event 99999 | Valid `name`, `price`, `capacity` | **404 Not Found**, message "Event 99999 not found" |
| TC-API-058 | GET `/api/events/{E2}/ticket-types/{T}` | Read a ticket type through an event it does not belong to | Negative | T belongs to E, E2 is a second event | None | **404 Not Found**, message "Ticket type {T} not found for event {E2}" |
| TC-API-059 | GET `/api/events/{E2}/claims/{C}` | Read a claim through an event it does not belong to | Negative | Claim C belongs to E, E2 is a second event | None | **404 Not Found**, message "Claim {C} not found for event {E2}" |
| TC-API-060 | GET `/api/events` with `Accept: application/hal+json` | List events as HAL | Positive | E exists | None | **200 OK**, `application/hal+json`. Body matches `event-hal-list.json` and contains E |
| TC-API-061 | GET `/api/events/{E}/ticket-types` with `Accept: application/hal+json` | List ticket types as HAL | Positive | T exists | None | **200 OK**, `application/hal+json`. Body matches `ticket-type-hal-list.json`, contains T, and links to E |

### Known contract gaps

The OpenAPI document at `/v3/api-docs` (OpenAPI 3.1.0, generated by springdoc) does not match
what the API sends. These are gaps in the document, not in the API. Each one is a reason the tests
check the repo's schemas instead of the document.

1. Every operation lists only `200`. The document does not mention `201`, `204`, `400`, `404`,
   `409` or `422`, and has no schema for the error body.
2. `startsAt` is declared `format: date-time`, but the API sends a local time with no offset, such
   as `2027-01-23T09:00:00`. A strict `date-time` check refuses it.
3. No response schema marks any field as required, so an empty object would pass.

### The tests that prove the two rules

**A retried claim never issues a second ticket.**

The proof is TC-API-002, `ClaimRetryTest.sameKeyReturnsTheFirstTicket`. The second request gets
`200` and the first claim's `id`. The event still has one claim.

Supporting tests:

- TC-API-027, `ClaimRetryTest.copiesSentAtTheSameMomentIssueOneTicket`. Ten copies sent together
  produce one ticket.
- TC-API-003, `ClaimRetryTest.retryAfterSellOutReturnsTheFirstTicket`. A retry that arrives after
  the last place is taken still gets the first ticket back, not `409`.

**A sold-out ticket type refuses new claims.**

The proof is TC-API-006, `SoldOutTest.claimForASoldOutTicketTypeIsRefused`. After the last place
is taken, a new claim gets `409` and the number of claims does not change.

Supporting test:

- TC-API-028, `SoldOutTest.buyersRacingForTheLastPlacesNeverOversell`. Ten buyers sent together for
  five places get exactly five tickets.

## Environment and tools

| Tool | What it does here |
| --- | --- |
| JDK 21 and Maven | Build the API and run the tests |
| Spring Boot test support | Starts the real API on a free port for each test class |
| JUnit 5 | Runs the tests |
| REST Assured | Sends the HTTP requests and checks the responses |
| REST Assured JSON Schema Validator | Checks a response against a schema file with `matchesJsonSchemaInClasspath` |
| Allure | Turns the results into a report with a page for each test, with every request and response attached |
| Checkstyle | Checks the style of the test code as well as the API code. A style error stops the build |
| Docker | Runs the whole suite in a container, so it runs the same way on any machine |
| GitHub Actions | Runs the container on every push, and saves the results |
| Postman and Newman | Explore the endpoints by hand, and run the same sanity checks from the command line |

To run the tests on your machine:

1. Run `./mvnw verify`.
2. Run `./mvnw allure:serve` to open the report in a browser.

To run the Postman collection:

1. Run `./mvnw spring-boot:run` to start the API on port 8080.
2. Run `npx newman run postman/frontline-tickets.postman_collection.json -e postman/local.postman_environment.json`.

The collection sends 38 requests and makes 159 checks. Like the REST Assured tests, each
request checks the status code, the `Content-Type` header, the body against the same JSON schemas
(copied into the collection's variables), and the links. It covers the happy path of every
endpoint and one request for each kind of error: invalid values on POST and PUT, a body that is
not JSON, an ID that is not a number, things that do not exist, a sold-out ticket type, and a
reused key. The CSV rows are not repeated in Postman. The collection makes its own events one year
ahead, so you can run it again on the same server. In the Postman app, import both files and run
the collection folders in order.

`./mvnw verify` also requires the tests to cover 100% of the API's code. `TicketsApiApplication`
is left out of that count, because the tests start the API through Spring and never call its
`main` method. Use `./mvnw test` to run the tests without the coverage check.

## Pipeline

`.github/workflows/api-tests.yml` runs on every push to any branch. It does four things:

1. It builds the test image from `Dockerfile`.
2. It runs the image. The container runs `./mvnw verify`, then builds the Allure report, and exits
   with the result of `verify`. A failed test, a Checkstyle error or a drop in coverage fails the
   run.
3. It uploads the results as an artifact called `test-results`, even when the run fails. GitHub
   keeps it for 14 days.
4. On a push to `main`, it also publishes the Allure report to GitHub Pages. This happens even
   when tests fail, so the page shows what broke. Pushes to other branches only save the
   artifact. See [The report on GitHub Pages](#the-report-on-github-pages).

The artifact has four folders:

| Folder | What it holds |
| --- | --- |
| `allure-report` | The Allure report. Open `index.html` in a browser. It is one file, so it opens without a server |
| `allure-results` | The raw Allure results, to build the report again or compare runs |
| `surefire-reports` | Maven's own XML and text results for each test class |
| `jacoco` | The coverage report. Open `index.html` |

To run the same container on your machine:

```bash
docker build -t frontline-tests .
docker run --name suite frontline-tests
docker cp suite:/suite/target/allure-report ./allure-report
docker rm suite
```

### Reading the Allure report

- The overview gives the number of tests that passed and failed.
- Each test's name starts with its ID from this plan, such as
  `TC-API-015: POST an invalid event. No name`. A row from a CSV file has its own entry.
- Each test shows passed or failed.
- A failed test shows the check that failed, with the expected and actual values, and the stack
  trace. For example, this is what TC-API-006 shows when the expected message has a typo:

  ```
  JSON path message doesn't match.
  Expected: Ticket TYPE 17 is sold out for event 35
    Actual: Ticket type 17 is sold out for event 35
  ```

- Each test lists every request it sent as an "HTTP exchange" step, with the request and the
  response attached. A failure shows exactly what was sent and what came back.

### The report on GitHub Pages

The Allure report for the latest push to `main` is at
https://prince-kofi-asiedu.github.io/frontline-ticketing-api-testing/.
Each push to `main` replaces it.

How the report gets there:

1. The `test` job saves `allure-report` as a Pages artifact with `actions/upload-pages-artifact`.
   It does this only on `main`, and only if the report exists.
2. The `publish-report` job deploys that artifact with `actions/deploy-pages`.
3. The run page shows the report's link next to the `publish-report` job.

Before the first publish, turn on Pages once. In the repo, go to **Settings > Pages > Build and
deployment > Source** and choose **GitHub Actions**.

If the page does not update:

| What you see | Why |
| --- | --- |
| `publish-report` fails with "Pages not enabled" | Pages is not turned on. Do the setting above |
| `publish-report` is skipped | The push was not to `main`, or the build stopped before the report existed |
| The page shows an old report | Your browser kept a copy. Reload the page |

Anyone can open the page. It holds only test data, such as made-up buyers and `example.com`
emails. Allure 3 also puts a Google Analytics tag in the report.

## Deliverables

| Deliverable | Where |
| --- | --- |
| This test plan | `TESTPLAN.md` |
| Automated tests | `src/test/java/com/frontline/tickets/` |
| Postman collection | `postman/frontline-tickets.postman_collection.json` and `postman/local.postman_environment.json` |
| Test container | `Dockerfile` |
| CI pipeline | `.github/workflows/api-tests.yml` |
| Allure report | https://prince-kofi-asiedu.github.io/frontline-ticketing-api-testing/ for `main`, and the `test-results` artifact of each GitHub Actions run |
| Defect log | A GitHub issue for each bug the tests find |
