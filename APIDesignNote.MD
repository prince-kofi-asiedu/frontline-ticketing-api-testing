# API design: claim a ticket

## The problem

A buyer clicks "Claim". The network is slow, so the browser sends the request again. Today that can produce two tickets for one purchase. We also need a clear answer when the tickets have run out.

## Words used in this note

- **Claim:** the record that one buyer got one ticket. One claim is one ticket.
- **Retry:** the same request sent again, usually because the first response did not arrive.
- **Idempotent:** sending a request twice has the same effect as sending it once.
- **Idempotency key:** a unique text that the website creates for each purchase. It lets the server recognise a retry.

## The resource

We add one new resource, the **claim**.

| Field | Where it comes from |
| --- | --- |
| `id` | The server creates it. It is also the ticket number |
| `idempotencyKey` | The website sends it in a header |
| `eventId` | The URI |
| `ticketTypeId`, `buyerName`, `buyerEmail` | The request body |
| `eventName`, `venue`, `startsAt` | Copied from the event |
| `ticketTypeName`, `price` | Copied from the ticket type |
| `claimedAt` | The server's clock |

**Why do responses leave out `idempotencyKey` and `buyerEmail`?** The API has no login, so anyone can read a claim. The website already has both values, because it sent them. The server stores them and uses them to recognise a retry.

**Why copy the event and ticket type details?** The existing API lets someone change a price or delete an event. The claim must still show what the buyer was sold at the time.

**Why is there no update or delete?** The founder wants the history kept. A claim never changes after it is created.

**What about VIP tickets?** A ticket type already has its own name, price, and capacity. VIP is another ticket type, so the claim feature does not change.

## The endpoints

| Verb | URI | What it does |
| --- | --- | --- |
| POST | `/api/events/{eventId}/claims` | Claim one ticket |
| GET | `/api/events/{eventId}/claims` | List the claims for an event |
| GET | `/api/events/{eventId}/claims/{id}` | Get one claim |

We use POST because the request creates something new. The existing endpoints follow the same pattern, and this feature does not change any of them.

The API has no login today. Claim responses show buyer names, so they need access control before real use.

Example request:

```http
POST /api/events/2/claims
Idempotency-Key: YOUR_KEY_GOES_HERE
Content-Type: application/json

{"ticketTypeId": 3, "buyerName": "Ama Mensah", "buyerEmail": "ama@example.com"}
```

## The status codes

These are the answers to the POST request:

| Code | Meaning |
| --- | --- |
| `201 Created` | A new ticket was issued. The `Location` header holds the URI of the claim |
| `200 OK` | This is a retry. Here is the ticket you already have. The `Location` header holds the URI of that claim |
| `400 Bad Request` | The key is missing or blank, the body cannot be read, a field in the body is wrong, or an ID in the URI is not a number |
| `404 Not Found` | The event or the ticket type does not exist |
| `409 Conflict` | This ticket type is sold out, or the event has already started |
| `422 Unprocessable Content` | This key was already used with different details |

**Why does a retry get `200` and not `201`?** `201` means that the request created something. A retry creates nothing. The claim in the body and the `Location` header are the same in both cases, so the website can show the ticket either way. The links may differ, because they show what the buyer can do now.

Example of a successful answer:

```http
HTTP/1.1 201 Created
Location: http://localhost:8080/api/events/2/claims/1
Content-Type: application/hal+json

{
  "id": 1,
  "eventId": 2,
  "eventName": "Tech in Kumasi",
  "venue": "Kumasi City Hall",
  "startsAt": "2027-01-23T09:00:00",
  "ticketTypeId": 3,
  "ticketTypeName": "Conference pass",
  "price": 300.00,
  "buyerName": "Ama Mensah",
  "claimedAt": "2026-12-17T10:27:18Z",
  "_links": {
    "self": { "href": "http://localhost:8080/api/events/2/claims/1" },
    "claim-ticket": { "href": "http://localhost:8080/api/events/2/claims" },
    "ticket-types": { "href": "http://localhost:8080/api/events/2/ticket-types" }
  }
}
```

Example of a sold-out answer. It has the same shape as the existing API errors:

```http
HTTP/1.1 409 Conflict
Content-Type: application/json

{
  "timestamp": "2026-12-17T10:27:16Z",
  "status": 409,
  "error": "Conflict",
  "message": "Ticket type 3 is sold out for event 2",
  "fields": {}
}
```

A claim for an event that has started gets the same `409` shape, with the message `Event 2 has already started, so ticket sales are closed`.

Both GET requests return `200`, or `404` when nothing is found. They keep working after an event is deleted, so its history stays readable. An existing event with no claims returns `200` with links and no `_embedded` field.

## The links in each response

Each successful claim response has a `_links` field. It tells the website what the buyer can do next.

The format is called HAL, so the content type is `application/hal+json`. If the website asks for `application/json`, it gets the same body with that content type.

| Link | Where it goes | When it is there |
| --- | --- | --- |
| `self` | This claim, or this list | Always |
| `claim-ticket` | `/api/events/{eventId}/claims` | Only if tickets can be claimed |
| `ticket-types` | `/api/events/{eventId}/ticket-types` | Only if tickets can be claimed |

Tickets can be claimed when the event exists, it has not started, and at least one of its ticket types is not full.

To use `claim-ticket`, send a POST request with a **new** idempotency key. The old key returns the old ticket.

The list is an object, because a plain array has no place for links. Each claim in the list has only its own `self` link:

```json
{
  "_embedded": {
    "claims": [
      { "id": 1, "_links": { "self": { "href": "http://localhost:8080/api/events/2/claims/1" } } }
    ]
  },
  "_links": {
    "self": { "href": "http://localhost:8080/api/events/2/claims" },
    "claim-ticket": { "href": "http://localhost:8080/api/events/2/claims" },
    "ticket-types": { "href": "http://localhost:8080/api/events/2/ticket-types" }
  }
}
```

This example shows only the `id` of the claim. In the real response, each claim has the same fields as the `201` example above.

**Why is there no link to the event?** Someone can delete the event, and then the link would not work. The claim already has a copy of the event details.

**Does `claim-ticket` promise a ticket?** No. Another buyer can take the last one first, or the event can start, so the server checks again when the POST arrives.

## What happens when the same request arrives twice

The website creates one key per purchase and sends the same key on every retry. The server saves the key with the claim.

| What happened | Answer to the second request | Tickets |
| --- | --- | --- |
| The first request worked, but its response was lost | `200` with the first claim | 1 |
| Both requests arrive at the same moment | One gets `201`, the other gets `200` with the same claim | 1 |
| The first request worked, then the tickets sold out | `200` with the first claim | 1 |
| The first request worked, then the event was deleted | `200` with the first claim | 1 |
| The first request worked, then the event started | `200` with the first claim | 1 |
| The first request got `400` or `404` | Nothing was saved, so the server checks the request again | 0 or 1 |
| The first request was refused because it was sold out | The server checks again: `409`, or `201` if places were added | 0 or 1 |
| The first request was refused because the event had started | The server checks again: `409`, or `201` if the event was moved to a later time | 0 or 1 |
| The same key arrives with different details, including a different event | `422` | 1 |
| A new key arrives with the same details | `201`, because this is a second purchase | 2 |

## How the server handles a claim

1. Check that the request is valid. If not, return `400`.
2. Look for a claim with this key. If one exists, return it with `200`, or return `422` if the details differ.
3. Find the event and the ticket type. If one is missing, return `404`.
4. Check the start time of the event. If the event has started, return `409`.
5. Count the claims for this ticket type. If the count has reached the capacity, return `409`.
6. Save the claim and return `201`.

**Why is the key checked before the start time and the capacity?** A buyer who got the last ticket may retry, and the retry may arrive after the event starts. If the server checked those first, it would wrongly answer "sold out" or "already started".

**Why is the start time checked before the capacity?** Someone can add places to a sold-out ticket type, but that does not help once the event has started. "Already started" is the more useful answer.

**When exactly do sales close?** At `startsAt`. That field has no time zone, so the server reads it as local time in the zone that the `tickets.time-zone` property sets. The default is Ghana (`Africa/Accra`), and one zone applies to every event.

**Why must steps 2 to 6 run for one request at a time?** Two requests could both count 4 of 5 tickets sold, and both save a claim. That would make 6 tickets. A lock makes the second request wait until the first has finished.

## Why we chose an idempotency key

The server cannot tell a retry from a new purchase by looking at the request alone. A buyer who retries and a buyer who wants a second ticket for a friend can send exactly the same details. Only the website knows which one it is, so the website must tell the server. The idempotency key is how it does that.

**How it works.** The website creates a new key when the checkout page opens, not when the buyer clicks "Claim". Otherwise a double click would make two keys and buy two tickets. The website keeps the key if the page reloads, and replaces it only for a new purchase. It sends that key with the request, and sends the same key again on every retry. The server saves the key with the claim. When a request arrives with a key that the server has already saved, the server returns the first claim and does not issue another ticket.

**Why it makes POST safe to retry.** A normal POST creates something new each time. With the key, the first request creates the claim, and every later copy finds it. The buyer can lose the connection and retry many times with the same key, and still gets one ticket.

**Why it still allows a second purchase.** A new purchase gets a new key, so the server treats it as a new claim. The buyer can use the same name and email address for both.

**Why a key covers all events.** A key names one purchase, and a purchase is for one event. If the same key arrives for another event, the website has a bug, so the server answers `422`. If each event had its own keys, the server would issue a second ticket and hide the bug.

**Why the key is saved with the claim.** The key lasts as long as the claim, so a late retry is still recognised. It also helps with disputes. Two claims with different keys were sent as two separate purchases.

**Why the key is required.** If it were optional, a website that forgot to send it would still create duplicate tickets. A request without a key, or with a blank key, gets `400`. If blank keys were accepted, different buyers would share the same key.
