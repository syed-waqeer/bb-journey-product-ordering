# Test data for PATCH /productOrder with application/xml

Start the mock service first with `mvn spring-boot:run`. It loads orders `30001` and `30002`.

## Postman

Import `xml-patch-tests.postman_collection.json` and run the whole collection in order. Every request checks its own result. To use another server, change the `baseUrl` variable.

## curl

Run from this folder. Change the order id, file and `Accept` using the table.

```bash
curl -i -X PATCH http://localhost:8080/productOrder/30001 \
  -H "Content-Type: application/xml" -H "Accept: application/xml" \
  --data-binary @requests/01-update-simple-fields.xml
```

## Requests and expected results

`Content-Type` is `application/xml`, except for the last one, which uses `application/yaml`.

| File | Order | Accept | Status | Expected result |
|---|---|---|---|---|
| `01-update-simple-fields.xml` | 30001 | `application/xml` | 200 | The four fields change; items and parties stay as they were |
| `02-clear-a-field.xml` | 30001 | `application/xml` | 200 | `description` is removed |
| `03-one-item-list.xml` | 30001 | `application/json` | 200 | JSON response, because of `Accept`; `note` is a list with one entry |
| `04-replace-a-list.xml` | 30001 | `application/json` | 200 | `note` now has exactly these two entries |
| `05-nested-object.xml` | 30001 | `application/xml` | 200 | `billingAccount` is added to the order |
| `06-change-state.xml` | 30002 | `application/xml` | 200 | `state` becomes `held` |
| `07-malformed-xml.xml` | 30001 | `application/xml` | 400 | `category` is not closed |
| `08-wrong-root-element.xml` | 30001 | `application/xml` | 400 | Root must be `ProductOrder` |
| `09-invalid-state.xml` | 30001 | `application/xml` | 400 | Not a state in the spec |
| `10-change-read-only-id.xml` | 30001 | `application/xml` | 400 | `id` cannot be changed |
| `11-dtd-not-allowed.xml` | 30001 | `application/xml` | 400 | DTDs are blocked for security |
| `12-order-not-found.xml` | 00000 | `application/xml` | 404 | Order `00000` does not exist |
| `13-unsupported-accept.xml` | 30001 | `text/plain` | 406 | PATCH cannot answer in `text/plain` |
| `14-unsupported-content-type.yaml` | 30001 | `application/json` | 415 | YAML is not supported |

The 400, 404, 406 and 415 requests must leave the order unchanged.
