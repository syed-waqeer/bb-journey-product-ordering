# Product Ordering mock (TMF622 v5)

Mock Spring Boot microservice for the Product Ordering API. Data is kept in memory and reset on restart.

## Run

Needs Java 17+ and Maven.

```bash
mvn spring-boot:run     # http://localhost:8080
mvn test
```

Two sample orders are loaded at start-up: `30001` (completed) and `30002` (acknowledged, so it can be cancelled).

## Structure

| Package | Role |
|---|---|
| `controller` | REST endpoints: `/productOrder`, `/cancelProductOrder`, `/hub`, `/listener` |
| `service` | Business rules, as interfaces with implementations in `service.impl` |
| `handler.patch` | One handler per patch format, picked by `Content-Type` |
| `handler` | `GlobalExceptionHandler`, which returns the spec's `Error` body |
| `event` | Sends events to `/hub` subscribers |
| `repository` | Thread-safe in-memory storage |
| `model` | API objects |

## PATCH content types

| Content-Type | Handler | Body |
|---|---|---|
| `application/json` | `MergePatchHandler` | Only the fields to change; `null` removes a field |
| `application/merge-patch+json` | `MergePatchHandler` | Same |
| `application/json-patch+json` | `JsonPatchHandler` | RFC 6902 operations |
| `application/json-patch-query+json` | `JsonPatchQueryHandler` | Operations with a filter in the path |
| `application/xml` | `XmlPatchHandler` | Only the fields to change; `xsi:nil="true"` removes a field |

To add another, implement `PatchHandler` as a Spring component and add the type to `@PatchMapping` in `ProductOrderController`.

## Try it

```bash
curl -X PATCH localhost:8080/productOrder/30001 -H 'Content-Type: application/merge-patch+json' \
  -d '{"@type":"ProductOrder","category":"B2B product order"}'

curl -X PATCH localhost:8080/productOrder/30001 -H 'Content-Type: application/json-patch+json' \
  -d '[{"op":"replace","path":"/category","value":"B2B product order"}]'

curl -X PATCH localhost:8080/productOrder/30001 -H 'Content-Type: application/json-patch-query+json' \
  -d '[{"op":"replace","path":"/productOrderItem/billingAccount/id?productOrderItem.id=120","value":"1889"}]'

curl -X PATCH localhost:8080/productOrder/30001 -H 'Content-Type: application/xml' \
  -d '<ProductOrder type="ProductOrder"><category>B2B product order</category></ProductOrder>'

curl -X POST localhost:8080/cancelProductOrder -H 'Content-Type: application/json' \
  -d '{"@type":"CancelProductOrder","cancellationReason":"Duplicate order","productOrder":{"@type":"ProductOrderRef","id":"30002"}}'
```

## Mock simplifications

- There is no authentication and no database.
- Cancelling takes effect at once, so the task comes back as `done`.
- `CSAId`, `CUGId` and `solutionIdentificationNumber` match `externalId` entries with that `externalIdentifierType`. The spec doesn't say where these ids live, so check this.
- `latestVersion` and `requestedCompletionDate` (on GET by id) are accepted but have no effect.
- Any http(s) callback is accepted by `/hub`. Restrict this before exposing the service.
