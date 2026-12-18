# PayLink Demo Video Guide

**Suggested length:** 12–15 minutes. The interface is in English, so the menu and button names below match what you will see on screen. Prepare the database before recording. Do not show environment files or secrets.

## 1. Before recording

### Start PayLink manually

Make sure PostgreSQL is running and the PayLink database exists. Open two PowerShell windows.

In the first window:

~~~powershell
cd "D:\Projects\fullStack in progress\PayLink\backend"
.\mvnw.cmd spring-boot:run
~~~

Wait for Spring Boot to start and confirm Flyway has applied migrations through V15.

In the second window:

~~~powershell
cd "D:\Projects\fullStack in progress\PayLink\frontend"
npm.cmd run dev
~~~

Open the dashboard at http://localhost:3000. Check the backend at http://localhost:8080/actuator/health and confirm the response status is UP.

If the Sara, Ahmed, Mona, and TERM-001 accounts are missing, run the seed SQL under “Seed Data & Accounts” in PAYLINK_MANUAL_TEST_GUIDE.txt once. Do not reset the database while preparing the demo.

### Seeded login accounts

These are the stable demo accounts seeded by the manual seed SQL and Flyway migrations. The database export you shared shows Sara currently has blocked=true. Before recording payment scenes, sign in as support or admin, open Customers, find Sara, and unblock her with a reason if the UI still shows her as blocked.

| Account | Login / phone | Password | Role and details |
| --- | --- | --- | --- |
| Sara Basic | +201000000001 | password123 | CUSTOMER, BASIC. Customer ID: 11111111-1111-1111-1111-111111111111. Wallet ID: aaaa1111-1111-1111-1111-111111111111. Seed balance: EGP 1,000.00. |
| Ahmed Verified | +201000000002 | password123 | CUSTOMER, VERIFIED. Customer ID: 22222222-2222-2222-2222-222222222222. Wallet ID: aaaa2222-2222-2222-2222-222222222222. Seed balance: EGP 50,000.00. |
| Mona LowBal | +201000000003 | password123 | CUSTOMER, BASIC. Customer ID: 33333333-3333-3333-3333-333333333333. Wallet ID: aaaa3333-3333-3333-3333-333333333333. Seed balance: EGP 52.50. |
| Kiosk Agent | +201000000004 | password123 | AGENT, terminal TERM-001. Customer/Agent ID: 44444444-4444-4444-4444-444444444444. Wallet ID: aaaa4444-4444-4444-4444-444444444444. |
| Downtown Agent | +201000000005 | password123 | AGENT, terminal TERM-002. Customer ID: 55555555-5555-5555-5555-555555555555. Wallet ID: aaaa5555-5555-5555-5555-555555555555. |
| Maadi Agent | +201000000006 | password123 | AGENT, terminal TERM-003. Customer ID: 66666666-6666-6666-6666-666666666666. Wallet ID: aaaa6666-6666-6666-6666-666666666666. |
| Alexandria Agent | +201000000007 | password123 | AGENT, terminal TERM-004. Customer ID: 77777777-7777-7777-7777-777777777777. Wallet ID: aaaa7777-7777-7777-7777-777777777777. |
| Administrator | admin | PayLinkAdmin2026! | ADMIN. |
| Support employee | support | PayLinkSupport2026! | SUPPORT. |

The three additional Agents are inserted by Flyway V15. Staff accounts are inserted by Flyway V14. Customer and agent passwords above are local demo passwords only; never use them for a shared or deployed environment.

System wallet (not a login account): PayLink Revenue customer ID 00000000-0000-0000-0000-000000000099; wallet ID 00000000-0000-0000-0000-000000000199. Do not log in as this account.

The seed balances are starting values, not guaranteed current balances. Wallets and payment history change as you run the demo.

## 2. Timed walkthrough and narration

### 00:00–00:40 | Introduction and system health

**Show:** Overview and the backend health check.

**Say:** “PayLink is a bill-payment and digital-wallet application. I’ll demonstrate the customer, agent, support, and admin workflows, followed by payment failures and reconciliation. The backend uses Spring Boot and PostgreSQL, and the dashboard is built with Next.js.”

Point out the API connection indicator. Keep credentials and environment files off screen.

### 00:40–02:00 | Customer login, wallet, and top-up

1. Sign in as Sara.
2. Open Overview, then Wallet. Show the available balance, held balance, and ledger history.
3. Add a small amount using the simulated card top-up.
4. Show the new TOP_UP ledger entry and updated balance.

**Say:** “The wallet balance is derived from ledger movements. A top-up appends a ledger entry instead of overwriting a stored balance.”

### 02:00–03:30 | Catalog, bill inquiry, and successful payment

1. Open Services. Show the billers and required fields. Select ElectroCo and point out meterNumber.
2. Open Bill inquiry and choose ElectroCo Electricity bill.
3. Enter MTR-DEMO-01 as the account reference and meterNumber, then click Retrieve bill.
4. Show the bill amount, fee, and total due. Click Continue to pay.
5. Save the payment reference as PAY_REF_COMPLETED.
6. Open Payments and show the Completed payment and its transition history, newest first.

**Say:** “The customer sees the bill and fee before paying. PayLink holds the funds before calling the biller, then records the final result.”

### 03:30–05:10 | Agent cash top-up and assisted payment

1. Sign out and sign in as Kiosk Agent (+201000000004).
2. Open Wallet, find Sara using +201000000001, and make a small Cash top-up.
3. Open Bill inquiry, choose an ElectroCo bill, set Paying customer ID to Sara’s ID, and confirm terminal TERM-001. Complete the payment.
4. Show the payment status and the commission credited to the agent wallet.

**Say:** “Agent and Support are separate roles. The Agent takes cash for another customer or pays on their behalf. The customer wallet is charged, and commission is credited to the Agent only after a successful payment.”

### 05:10–06:40 | Biller refusal and releasing a hold

Use API Explorer to simulate a provider outcome; the customer-facing form does not expose test-only biller behavior.

1. Select Payments -> Create payment.
2. Submit a 100 EGP AquaCo payment for Sara using service ID 00000000-0000-0000-0000-000000000202 and mockOutcome=FAIL:

   ~~~json
   {
     "customerId": "11111111-1111-1111-1111-111111111111",
     "serviceId": "00000000-0000-0000-0000-000000000202",
     "amount": 100,
     "idempotencyKey": "video-aquaco-failure-01",
     "accountReference": "WTR-DEMO-01",
     "fields": {
       "accountNumber": "WTR-DEMO-01",
       "mockOutcome": "FAIL"
     }
   }
   ~~~

3. Show the final Refunded state and the transition path FundsHeld -> SentToBiller -> Failed -> Refunded. Open Wallet and show that held funds were released.

### 06:40–08:00 | Unknown payment and duplicate callback

1. In API Explorer, select Payments -> Create payment. Use TopUpNet service ID 00000000-0000-0000-0000-000000000203, amount 100, phoneNumber, and mockOutcome=UNKNOWN.
2. Save the reference as PAY_REF_UNKNOWN. Show Unknown status and held funds.
3. Select Integrations -> TopUpNet callback. Keep the X-Biller-Secret header and set the payment reference and state to Completed.
4. Send the callback twice. Show both successful responses, one completed payment, and a zero held balance.

**Say:** “Unknown does not automatically refund the customer. Funds remain held until a confirmed outcome or reconciliation resolves the payment. A duplicate callback cannot charge the customer twice.”

### 08:00–09:10 | Payment limits and clear rejection reason

1. In API Explorer, submit an ElectroCo payment for 10001 EGP, above the 10000 EGP single-payment maximum.
2. Show the Rejected response and its reason.
3. Explain the daily limits: EGP 5,000 for BASIC customers and EGP 30,000 for VERIFIED customers. Fees are excluded from the daily bill-amount total.

For a live daily-limit demonstration, use a clean demo database or a fresh BASIC customer so previous payments do not affect the result. The integration test demonstrates a 4,900 EGP payment followed by a 200 EGP payment and verifies the daily-limit rejection.

### 09:10–10:30 | Refund approval and account control

1. Sign in as Sara and open Refunds. Select the completed ElectroCo payment from this demo, enter a reason such as “Video demo refund,” and submit the request.
2. Sign out and sign in as support. Open Refunds and approve the request.
3. Show the refund status and returned amount in Sara’s wallet. If the payment was Agent-assisted, show the commission reversal as well.
4. In Customers, find Mona by phone, block the account with a reason, then unblock it.

**Say:** “Support reviews refund requests and manages account blocks. Support cannot perform an Agent cash top-up.”

### 10:30–12:30 | Admin: registration, Agents, catalog, configuration, and reports

Sign in as admin:

1. To show registration, open API Explorer -> Customers -> Register customer. Use a phone number that is not already registered. Show the response with BASIC verification, then find that phone under Customers and upgrade the account to VERIFIED with a reason.
2. Open Agents, look up TERM-001, and show its assigned Agent. If needed, create a separate demo Agent to show onboarding.
3. Open Services. Add a temporary biller named Video Demo Biller with a unique code such as VIDEODEMO. Edit it, add a temporary service, then disable the service and biller at the end of the scene. Do not modify ElectroCo, AquaCo, or TopUpNet.
4. Open Operations and show current fees, limits, and promotion settings. If you change a promotion, note its original values and restore them after the demo with a reason.
5. Upload a settlement record that conflicts with a failed payment and show the reconciliation discrepancy. Then show the daily report with payment count, fees, commissions, and failures by biller.
6. Open Overview and show the admin dashboard and recent audit activity. Alternatively, use API Explorer -> Administration -> List recent audit logs to show the action, actor, reason, and timestamp.

### 12:30–13:30 | Automated tests and conclusion

Run verification before recording and save the summary. During the video, show the summary rather than waiting for the full run:

~~~powershell
cd "D:\Projects\fullStack in progress\PayLink\backend"
.\mvnw.cmd -B clean verify
~~~

The latest verified run completed 62 tests successfully and passed the JaCoCo gate with 93.03% coverage across the measured feature-domain and biller-adapter scope. Briefly show docs/requirements-implementation-audit.md as the requirement checklist.

**Closing narration:** “We covered role-based access, customer and agent wallet flows, payment states, provider failures, callbacks, refunds, reconciliation, reporting, and audit history. A 100-payments-per-second workload is prepared under backend/load-test, but it requires a separate disposable database and has not been measured, so I’m not presenting it as a measured result.”

## 3. Optional hard-case scenes

These cases are documented in PAYLINK_MANUAL_TEST_GUIDE.txt and covered by backend tests. Add them only if the reviewer asks for deeper evidence:

- **Idempotency:** Send the same idempotencyKey twice. Show the same payment ID/reference and no duplicate charge.
- **Timeout:** For ElectroCo, send mockDelayMs=\"11000\". Wait for Unknown, then repeat with the same key and show no second payment or hold.
- **BASIC vs VERIFIED daily limits:** Use a fresh demo customer to show the daily cap before and after verification.
- **Velocity:** Make six attempts in 60 seconds using a dedicated account. The sixth is rejected and the account is temporarily blocked. Showing the automated test result is faster than making all six requests live.
- **Concurrent spend:** The integration test submits two simultaneous payments against a balance that covers only one, then verifies one success, one rejection, and no negative balance.
- **Notification retry:** The test simulates an SMS outage, verifies the payment remains Completed, and checks that the notification becomes UNDELIVERED after retries.
- **NetCo reconciliation:** Export a CSV batch, upload a conflicting settlement result, and show the discrepancy in Operations.

## 4. Final checklist

- [ ] Audio is clear; no .env file or private secrets appear on screen.
- [ ] Health check is UP and each role can sign in and sign out.
- [ ] Save the payment references and refund ID while recording.
- [ ] Unblock Sara if necessary; disable the temporary biller/service and restore any changed fee or promotion settings.
- [ ] Do not claim NFR-3 passed unless you have an actual load-test result.
- [ ] Save the video with a clear filename and play it once before submitting.
