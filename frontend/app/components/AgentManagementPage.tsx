"use client";

import { useState, type FormEvent } from "react";
import { apiRequest, jsonBody } from "../api/http";
import { Feedback } from "./Feedback";
import { CompactId } from "./CompactId";

type Agent = { id: string; name: string; phone: string; verificationLevel: string; blocked: boolean; blockedUntil: string | null };

export function AgentManagementPage({ authorization }: { authorization: string }) {
  const [form, setForm] = useState({ name: "", phone: "", terminalId: "", password: "" });
  const [terminalId, setTerminalId] = useState("");
  const [agent, setAgent] = useState<Agent | null>(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const created = await apiRequest<Agent>("/api/agents", authorization, { method: "POST", body: jsonBody(form) });
      setAgent(created); setTerminalId(form.terminalId); setMessage("Agent account created and terminal assigned."); setError(false);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not create the agent."); setError(true); }
    finally { setBusy(false); }
  }

  async function lookup(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try { setAgent(await apiRequest<Agent>(`/api/agents/terminals/${encodeURIComponent(terminalId)}`, authorization)); setMessage("Terminal assignment loaded."); setError(false); }
    catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not find the terminal."); setError(true); }
    finally { setBusy(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> AGENT NETWORK</div><h1>Agent <span>management</span></h1><p>Onboard field agents and manage terminal assignments.</p></div></section>
    <section className="wallet-tools-grid">
      <div className="panel wallet-load-panel"><div className="panel-heading"><div><h2>Onboard agent</h2><p>Create an agent login with an assigned terminal</p></div></div>
        <form className="form-stack" onSubmit={submit}><label>Agent name</label><input required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} /><label>Phone number</label><input required value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} dir="ltr" /><label>Terminal ID</label><input required value={form.terminalId} onChange={(e) => setForm({ ...form, terminalId: e.target.value })} dir="ltr" /><label>Temporary password</label><input required minLength={8} type="password" value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} /><button className="primary-button" disabled={busy}>Create agent</button></form>
      </div>
      <div className="panel topup-panel"><div className="panel-heading"><div><h2>Terminal directory</h2><p>Look up an agent by terminal assignment</p></div></div>
        <form className="form-stack" onSubmit={lookup}><label>Terminal ID</label><div className="input-row"><input required value={terminalId} onChange={(e) => setTerminalId(e.target.value)} dir="ltr" placeholder="TERM-001" /><button className="primary-button" disabled={busy}>Find agent</button></div></form>
        {agent && <div className="customer-profile"><div className="profile-avatar">{agent.name.slice(0, 1).toUpperCase()}</div><div><strong>{agent.name}</strong><p>{agent.phone}</p></div><span className="status-chip positive">{agent.blocked ? "Blocked" : "Active"}</span><dl><dt>Agent ID</dt><dd><CompactId value={agent.id} /></dd><dt>Terminal</dt><dd><CompactId value={terminalId} /></dd></dl></div>}
      </div>
    </section>
    {message && <Feedback message={message} error={error} />}
  </>;
}
