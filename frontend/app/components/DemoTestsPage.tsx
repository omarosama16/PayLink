"use client";

import { useState, type FormEvent } from "react";
import { Feedback } from "./Feedback";

const SARA = "11111111-1111-1111-1111-111111111111";
const AHMED = "22222222-2222-2222-2222-222222222222";
const ELECTRICITY = "00000000-0000-0000-0000-000000000201";
const WATER = "00000000-0000-0000-0000-000000000202";
const MOBILE = "00000000-0000-0000-0000-000000000203";

type Scenario = {
  id: string;
  title: string;
  description: string;
  checks: string;
  steps: string[];
  expected: string;
  method: "GET" | "POST";
  path: string;
  headers: string;
  body: string;
};
type ApiResult = { status: number; statusText: string; responseHeaders: string; body: string; sent: string };

function paymentBody(customerId: string, serviceId: string, amount: number, key: string, fields: Record<string, string>) {
  return JSON.stringify({
    customerId,
    serviceId,
    amount,
    idempotencyKey: key,
    accountReference: fields.accountNumber ?? fields.phoneNumber ?? "MTR-DEMO-01",
    fields,
  }, null, 2);
}

function initialScenarios(customerId: string): Scenario[] {
  const sara = customerId || SARA;
  return [
    {
      id: "single-limit", title: "Single-payment limit", description: "Checks that the backend enforces the maximum amount allowed for one payment.", checks: "The payment must be rejected before funds are captured, and the response should explain that the single-payment limit was exceeded.", steps: ["Send the prepared EGP 10,001 ElectroCo request.", "Read the HTTP status and backend error body below."], expected: "A clear limit rejection. A successful payment means the configured limit or request data needs review.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(AHMED, ELECTRICITY, 10001, "video-single-limit-01", { meterNumber: "MTR-DEMO-01" }),
    },
    {
      id: "daily-first", title: "Daily limit · first payment", description: "Starts the daily-limit scenario with an EGP 29,900 payment.", checks: "Confirms a fresh VERIFIED account can make the first payment below its EGP 30,000 daily cap.", steps: ["Use a VERIFIED account with no payments today and enough wallet balance.", "Send this request once.", "Only after it succeeds, send the exceeding-payment request below."], expected: "The first payment is accepted. Previous payments today may cause an earlier rejection.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(AHMED, ELECTRICITY, 29900, "video-daily-limit-first-01", { meterNumber: "MTR-DEMO-01" }),
    },
    {
      id: "daily-second", title: "Daily limit · exceeding payment", description: "Adds EGP 200 after the first payment, taking the daily total above EGP 30,000.", checks: "Verifies the daily cap uses the customer's accumulated payment amount and rejects the over-limit payment with a reason.", steps: ["Confirm the first EGP 29,900 request succeeded for the same customer.", "Keep the same customerId in this request.", "Send this request and inspect the rejection body."], expected: "A daily-limit rejection. The result depends on the account's other payments today.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(AHMED, ELECTRICITY, 200, "video-daily-limit-second-01", { meterNumber: "MTR-DEMO-02" }),
    },
    {
      id: "provider-failure", title: "Provider failure and hold release", description: "Simulates AquaCo refusing the payment after PayLink starts processing it.", checks: "Checks the backend's payment-state flow and that the held wallet funds are released after a confirmed provider failure.", steps: ["Make sure Sara is not blocked and has enough balance.", "Send the request with mockOutcome set to FAIL.", "Use the returned payment reference in Payments, then review Sara's Wallet ledger and held balance."], expected: "A final failed/refunded outcome, an explanatory reason, and no remaining hold for this payment.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(sara, WATER, 100, "video-aquaco-fail-01", { accountNumber: "WTR-DEMO-01", mockOutcome: "FAIL" }),
    },
    {
      id: "unknown-payment", title: "Unknown payment", description: "Simulates a TopUpNet request whose outcome is not known yet.", checks: "Checks that PayLink preserves the payment as Unknown and keeps its funds held until a callback confirms the outcome.", steps: ["Make sure Sara is not blocked and has enough balance.", "Send this request with mockOutcome set to UNKNOWN.", "Copy the payment reference from the response into the callback card below."], expected: "An Unknown payment and a wallet hold that remains until the callback is processed.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(sara, MOBILE, 100, "video-topupnet-unknown-01", { phoneNumber: "+201000000001", mockOutcome: "UNKNOWN" }),
    },
    {
      id: "callback", title: "TopUpNet callback", description: "Sends the provider's successful outcome for the Unknown payment.", checks: "Checks callback authentication, state resolution, and idempotent handling of duplicate provider notifications.", steps: ["Replace PASTE_PAYMENT_REFERENCE_HERE with the reference from Unknown payment.", "Send once and inspect the backend response.", "Send again without changing the request.", "Review the payment and wallet to confirm it completed once and the hold was captured once."], expected: "Both callbacks are accepted safely; the payment resolves to Completed without a duplicate charge.", method: "POST", path: "/api/biller-callbacks/topupnet", headers: JSON.stringify({ "X-Biller-Secret": "local-dev-topup-secret" }, null, 2),
      body: JSON.stringify({ paymentReference: "PASTE_PAYMENT_REFERENCE_HERE", state: "Completed", occurredAt: new Date().toISOString(), message: "Video demo callback" }, null, 2),
    },
    {
      id: "idempotency", title: "Idempotent payment request", description: "Repeats one payment command using the same idempotency key.", checks: "Checks that a retry returns the original payment outcome and does not create another payment or wallet charge.", steps: ["Send the request once and note its payment ID/reference.", "Send it again without changing any field, especially idempotencyKey.", "Compare the responses and check the wallet ledger."], expected: "The repeated request points to the same payment and creates no additional charge.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(sara, ELECTRICITY, 10, "video-idempotency-01", { meterNumber: "MTR-DEMO-01" }),
    },
    {
      id: "missing-field", title: "Required-field validation", description: "Sends an ElectroCo request without the required meterNumber field.", checks: "Checks that backend validation rejects incomplete payment data and identifies the missing required field.", steps: ["Leave fields empty as prepared, or remove meterNumber from the request body.", "Send the request and inspect the error response."], expected: "A validation error naming meterNumber; no payment should be created or charged.", method: "POST", path: "/api/payments", headers: "{}",
      body: paymentBody(sara, ELECTRICITY, 10, "video-missing-field-01", {}),
    },
  ];
}

export function DemoTestsPage({ customerId, role }: { customerId: string; role: string }) {
  const [scenarios, setScenarios] = useState(() => initialScenarios(customerId));
  const [results, setResults] = useState<Record<string, ApiResult>>({});
  const [busyId, setBusyId] = useState("");
  const [error, setError] = useState("");
  const [copied, setCopied] = useState("");

  async function copyText(id: string, value: string) {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(id);
      window.setTimeout(() => setCopied(""), 1500);
    } catch { setError("Clipboard access is unavailable in this browser."); }
  }

  function update(id: string, field: "path" | "headers" | "body", value: string) {
    setScenarios((items) => items.map((item) => item.id === id ? { ...item, [field]: value } : item));
  }

  async function send(event: FormEvent<HTMLFormElement>, scenario: Scenario) {
    event.preventDefault();
    setBusyId(scenario.id); setError("");
    try {
      const headers = JSON.parse(scenario.headers || "{}") as Record<string, string>;
      const hasBody = scenario.method !== "GET" && scenario.body.trim().length > 0;
      if (hasBody) JSON.parse(scenario.body);
      if (!scenario.path.startsWith("/")) throw new Error("Request path must start with /.");
      const requestHeaders = new Headers(headers);
      if (hasBody && !requestHeaders.has("Content-Type")) requestHeaders.set("Content-Type", "application/json");
      const sent = JSON.stringify({
        method: scenario.method,
        url: `/api/backend${scenario.path}`,
        headers: Object.fromEntries(requestHeaders.entries()),
        ...(hasBody ? { body: JSON.parse(scenario.body) as unknown } : {}),
      }, null, 2);
      const response = await fetch(`/api/backend${scenario.path}`, {
        method: scenario.method,
        headers: requestHeaders,
        cache: "no-store",
        ...(hasBody ? { body: scenario.body } : {}),
      });
      const responseText = await response.text();
      let formatted = responseText;
      try { formatted = JSON.stringify(JSON.parse(responseText), null, 2); } catch { /* Preserve a plain-text backend response. */ }
      setResults((current) => ({ ...current, [scenario.id]: {
        status: response.status,
        statusText: response.statusText,
        responseHeaders: JSON.stringify(Object.fromEntries(response.headers.entries()), null, 2),
        body: formatted || "<empty response>",
        sent,
      } }));
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : "Could not send request.");
    } finally { setBusyId(""); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> VIDEO DEMO</div><h1>Backend <span>API tests</span></h1><p>Each button sends one real request to the backend. Inspect the exact request and response for every scenario.</p></div></section>
    <section className="panel full-panel demo-note"><div className="panel-heading"><div><h2>Test setup</h2><p>Sign in first. Requests pass through the backend proxy using your current session; the response shown below is returned by the backend.</p></div></div>
      <div className="quote-detail"><span>Signed-in role</span><strong>{role || "Guest"}</strong></div>
      <div className="quote-detail"><span>Customer account for Sara scenarios</span><strong dir="ltr">{customerId || SARA}</strong></div>
      <Feedback message="Sara may be blocked in the seeded database. Unblock her before payment scenarios. For the daily-limit requests, use a fresh VERIFIED account with no payments today; edit both customerId values below if needed." />
      {error && <Feedback message={error} error />}
    </section>
    <section className="demo-test-list">
      {scenarios.map((scenario) => {
        const result = results[scenario.id];
        return <article className="panel demo-scenario" key={scenario.id}>
          <div className="panel-heading"><div><div className="demo-card-kicker">BACKEND TEST SCENARIO</div><h2>{scenario.title}</h2><p>{scenario.description}</p></div><span className="api-method method-post">{scenario.method}</span></div>
          <div className="demo-explanation"><div><strong>What this tests</strong><p>{scenario.checks}</p></div><div><strong>How to run it</strong><ol>{scenario.steps.map((step) => <li key={step}>{step}</li>)}</ol></div><div><strong>Expected result</strong><p>{scenario.expected}</p></div></div>
          <form className="form-stack" onSubmit={(event) => void send(event, scenario)}>
            <label>Request path</label>
            <input value={scenario.path} onChange={(event) => update(scenario.id, "path", event.target.value)} dir="ltr" spellCheck={false} />
            <label>Request headers (JSON)</label>
            <textarea className="api-editor headers-editor" value={scenario.headers} onChange={(event) => update(scenario.id, "headers", event.target.value)} spellCheck={false} dir="ltr" />
            <label>Request body (JSON)</label>
            <textarea className="api-editor demo-request-body" value={scenario.body} onChange={(event) => update(scenario.id, "body", event.target.value)} spellCheck={false} dir="ltr" />
            <button className="primary-button" type="submit" disabled={!!busyId}>{busyId === scenario.id ? "Sending request…" : `Send ${scenario.method} request`}</button>
          </form>
          {result && <div className="demo-response-area">
            <div className="demo-result-heading"><div><span className="eyebrow-line" /><span>BACKEND RESULT</span></div><span className={`demo-http-status ${result.status >= 400 ? "is-error" : "is-success"}`}>HTTP {result.status} {result.statusText}</span></div>
            <div className="demo-response-panel"><div className="demo-code-heading"><div><strong>Response body</strong><small>Returned by the backend</small></div><button type="button" className="secondary-button copy-button" onClick={() => void copyText(`${scenario.id}-response`, result.body)}>{copied === `${scenario.id}-response` ? "Copied" : "Copy JSON"}</button></div><pre className="api-response demo-json-response" dir="ltr">{result.body}</pre></div>
            <details className="demo-technical-details"><summary>Request sent and response headers</summary><div className="demo-response-grid"><div className="demo-response-panel"><div className="demo-code-heading"><div><strong>Exact request</strong><small>Method, URL, headers, and body</small></div><button type="button" className="secondary-button copy-button" onClick={() => void copyText(`${scenario.id}-request`, result.sent)}>{copied === `${scenario.id}-request` ? "Copied" : "Copy request"}</button></div><pre className="api-response" dir="ltr">{result.sent}</pre></div><div className="demo-response-panel"><div className="demo-code-heading"><div><strong>Response headers</strong><small>HTTP metadata returned by the server</small></div></div><pre className="api-response" dir="ltr">{result.responseHeaders}</pre></div></div></details>
          </div>}
        </article>;
      })}
    </section>
  </>;
}
