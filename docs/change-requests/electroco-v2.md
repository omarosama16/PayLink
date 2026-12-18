# ElectroCo API v2 change

The brief specifies that v2 renames request fields, sends amounts in piastres, and
requires signed requests, but does not publish the exact wire field names or signing
algorithm. This implementation therefore defines a local mock contract for the
change request:

| v2 JSON field | Meaning |
|---|---|
| `payment_reference` | PayLink payment or inquiry reference |
| `account_id` | ElectroCo meter number |
| `amount_piasters` | Bill amount multiplied by 100, as an integer; omitted for inquiry/status requests |
| `request_signature` | Lowercase hex HMAC-SHA256 of `payment_reference + LF + account_id + LF + amount_piasters` |

`PAYLINK_ELECTROCO_API_SECRET` configures the signing key. The normalized biller
interface and payment-processing modules remain unchanged. The mock adapter builds
and verifies the v2 request before invoking the existing local mock outcome behavior;
replace that mock transport with the real ElectroCo client when its API contract is
provided.

Changed implementation files:

- `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoAdapter.java`
- `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2Request.java`
- `backend/src/main/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2RequestFactory.java`
- `backend/src/main/resources/application.properties`
- `backend/src/test/java/com/paylink/backend/features/billerintegration/infrastructure/adapter/ElectroCoV2RequestFactoryTests.java`
