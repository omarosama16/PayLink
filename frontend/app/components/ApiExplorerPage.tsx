"use client";

import { useMemo, useState, type FormEvent } from "react";
import { endpoints, type Endpoint } from "../api/endpoints";
import { Feedback } from "./Feedback";

function bodyFor(endpoint: Endpoint) {
  if (!endpoint.body) return "";
  return typeof endpoint.body === "string" ? endpoint.body : JSON.stringify(endpoint.body, null, 2);
}

export function ApiExplorerPage({ authorization }: { authorization: string }) {
  const [selectedIndex, setSelectedIndex] = useState(0);
  const [path, setPath] = useState(endpoints[0].path);
  const [body, setBody] = useState(bodyFor(endpoints[0]));
  const [headers, setHeaders] = useState(JSON.stringify(endpoints[0].headers ?? {}, null, 2));
  const [responseBody, setResponseBody] = useState("");
  const [status, setStatus] = useState<number | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const endpoint = endpoints[selectedIndex];
  const groups = useMemo(() => [...new Set(endpoints.map((item) => item.group))], []);

  function selectEndpoint(index: number) {
    const next = endpoints[index];
    setSelectedIndex(index); setPath(next.path); setBody(bodyFor(next));
    setHeaders(JSON.stringify(next.headers ?? {}, null, 2)); setResponseBody(""); setStatus(null); setMessage("");
  }

  async function send(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage(""); setResponseBody(""); setStatus(null);
    try {
      const requestHeaders = new Headers(JSON.parse(headers || "{}") as Record<string, string>);
      if (body.trim() && !requestHeaders.has("Content-Type")) requestHeaders.set("Content-Type", "application/json");
      const response = await fetch(`/api/backend${path.startsWith("/") ? path : `/${path}`}`, {
        method: endpoint.method,
        headers: requestHeaders,
        cache: "no-store",
        ...(body.trim() && endpoint.method !== "GET" ? { body } : {}),
      });
      const contentType = response.headers.get("content-type") ?? "";
      const raw = await response.text();
      const formatted = contentType.includes("application/json") ? JSON.stringify(JSON.parse(raw), null, 2) : raw;
      setStatus(response.status); setResponseBody(formatted || (response.ok ? "Completed with no response body." : `Request failed (${response.status})`));
      if (!response.ok) {
        let errorMessage = `Request failed (${response.status})`;
        try { const payload = JSON.parse(raw) as { message?: string; error?: string }; errorMessage = payload.message ?? payload.error ?? errorMessage; } catch { /* Keep status text. */ }
        setMessage(errorMessage);
      }
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not send request."); }
    finally { setBusy(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> DEVELOPER TOOLS</div><h1>API <span>Explorer</span></h1><p>Inspect and call backend routes directly. Customer and operations screens are available in the workspace menu.</p></div></section>
    <section className="api-explorer-grid">
      <div className="panel api-endpoints-panel"><div className="panel-heading"><div><h2>Backend routes</h2><p>{endpoints.length} endpoints · grouped by feature</p></div></div><div className="api-endpoint-list">{groups.map((group) => <div className="api-route-group" key={group}><h3>{group}</h3>{endpoints.map((item, index) => item.group === group && <button key={`${item.method}-${item.path}`} className={`api-endpoint-item ${selectedIndex === index ? "selected" : ""}`} onClick={() => selectEndpoint(index)}><span className={`api-method method-${item.method.toLowerCase()}`}>{item.method}</span><span className="api-endpoint-copy"><strong>{item.description}</strong><code>{item.path}</code></span></button>)}</div>)}</div></div>
      <div className="api-workspace"><div className="panel api-request-panel"><div className="panel-heading"><div><h2>{endpoint.description}</h2><p>{endpoint.access} access · {endpoint.method}</p></div></div><form className="form-stack" onSubmit={send}><label>Request path</label><input value={path} onChange={(event) => setPath(event.target.value)} dir="ltr" spellCheck={false} /><label>Additional headers (JSON)</label><textarea className="api-editor headers-editor" value={headers} onChange={(event) => setHeaders(event.target.value)} spellCheck={false} /><label>Request body (JSON)</label><textarea className="api-editor" value={body} onChange={(event) => setBody(event.target.value)} placeholder="No request body" spellCheck={false} /><button className="primary-button" disabled={busy}>{busy ? "Sending…" : `Send ${endpoint.method} request`}</button></form>{!authorization && endpoint.access !== "Public" && endpoint.access !== "Biller secret" && <Feedback message="Sign in above to call this endpoint." />}{message && <Feedback message={message} error />}</div>
        <div className="panel api-response-panel"><div className="panel-heading"><div><h2>Response</h2><p>{status === null ? "No request sent" : `HTTP ${status}`}</p></div><span className={`live-tag ${status !== null && status >= 400 ? "api-error-tag" : ""}`}><i /> {status === null ? "READY" : status < 400 ? "RESPONSE" : "ERROR"}</span></div><pre className="api-response" dir="ltr">{responseBody || "Endpoint response will appear here."}</pre></div>
      </div>
    </section>
  </>;
}
