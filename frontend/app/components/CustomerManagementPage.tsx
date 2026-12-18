"use client";

import { useEffect, useState, type FormEvent } from "react";
import { apiRequest, jsonBody } from "../api/http";
import { Feedback } from "./Feedback";
import { CompactId } from "./CompactId";

type Customer = { id: string; name: string; phone: string; verificationLevel: string; blocked: boolean; blockedUntil: string | null };

export function CustomerManagementPage({ authorization }: { authorization: string }) {
  const [customerPhone, setCustomerPhone] = useState("");
  const [customer, setCustomer] = useState<Customer | null>(null);
  const [name, setName] = useState("");
  const [phone, setPhone] = useState("");
  const [password, setPassword] = useState("");
  const [reason, setReason] = useState("");
  const [blockedUntil, setBlockedUntil] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);
  const [directory, setDirectory] = useState<Customer[]>([]);
  const [directorySearch, setDirectorySearch] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");
  const [directoryPage, setDirectoryPage] = useState(0);
  const [directoryTotal, setDirectoryTotal] = useState(0);
  const [directoryLoading, setDirectoryLoading] = useState(true);
  const [directoryError, setDirectoryError] = useState("");
  const [directoryVersion, setDirectoryVersion] = useState(0);

  useEffect(() => {
    let active = true;
    const query = new URLSearchParams({ search: appliedSearch, page: String(directoryPage), size: "15" });
    void apiRequest<{ customers: Customer[]; total: number }>(`/api/admin/customers?${query}`, authorization)
      .then((result) => { if (active) { setDirectory(result.customers); setDirectoryTotal(result.total); setDirectoryError(""); } })
      .catch((cause) => { if (active) setDirectoryError(cause instanceof Error ? cause.message : "Could not load customer accounts."); })
      .finally(() => { if (active) setDirectoryLoading(false); });
    return () => { active = false; };
  }, [authorization, appliedSearch, directoryPage, directoryVersion]);

  async function run(action: () => Promise<unknown>, success: string) {
    setBusy(true); setMessage("");
    try { await action(); setMessage(success); setError(false); }
    catch (cause) { setMessage(cause instanceof Error ? cause.message : "The request could not be completed."); setError(true); }
    finally { setBusy(false); }
  }

  function reloadDirectory() { setDirectoryLoading(true); setDirectoryVersion((version) => version + 1); }

  async function register(event: FormEvent) {
    event.preventDefault();
    await run(async () => {
      const created = await apiRequest<Customer>("/api/customers", authorization, { method: "POST", body: jsonBody({ name, phone, password }) });
      setCustomer(created); setName(""); setPhone(""); setPassword(""); setDirectoryPage(0); reloadDirectory();
    }, "Customer account created.");
  }

  async function lookup(event: FormEvent) {
    event.preventDefault();
    await run(async () => setCustomer(await apiRequest<Customer>(`/api/customers/by-phone?phone=${encodeURIComponent(customerPhone.trim())}`, authorization)), "Customer profile loaded.");
  }

  function searchDirectory(event: FormEvent) { event.preventDefault(); const nextSearch = directorySearch.trim(); if (nextSearch !== appliedSearch || directoryPage !== 0) setDirectoryLoading(true); setDirectoryPage(0); setAppliedSearch(nextSearch); }

  async function customerAction(action: "verification" | "block" | "unblock") {
    await run(async () => {
      const updated = await apiRequest<Customer>(`/api/customers/${customer?.id}/${action}`, authorization, {
        method: "PATCH", body: jsonBody({ reason, blockedUntil: action === "block" && blockedUntil ? new Date(blockedUntil).toISOString() : null }),
      });
      setCustomer(updated);
      reloadDirectory();
    }, action === "verification" ? "Customer verification updated." : action === "block" ? "Customer access blocked." : "Customer access restored.");
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> CUSTOMER OPERATIONS</div><h1>Customer <span>accounts</span></h1><p>Register customers, review account status, and manage verification or access.</p></div></section>
    <section className="wallet-tools-grid">
      <div className="panel wallet-load-panel"><div className="panel-heading"><div><h2>New customer</h2><p>Create a customer login and wallet profile</p></div></div>
        <form className="form-stack" onSubmit={register}><label>Full name</label><input required value={name} onChange={(e) => setName(e.target.value)} placeholder="Customer name" /><label>Phone number</label><input required value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+201…" dir="ltr" /><label>Temporary password</label><input required minLength={8} type="password" value={password} onChange={(e) => setPassword(e.target.value)} /><button className="primary-button" disabled={busy}>Create customer</button></form>
      </div>
      <div className="panel topup-panel"><div className="panel-heading"><div><h2>Find a customer</h2><p>Search by the phone number on their account</p></div></div>
        <form className="form-stack" onSubmit={lookup}><label>Customer phone</label><div className="input-row"><input required value={customerPhone} onChange={(e) => setCustomerPhone(e.target.value)} placeholder="+201…" dir="ltr" /><button className="primary-button" disabled={busy}>Find customer</button></div></form>
        {customer && <div className="customer-profile"><div className="profile-avatar">{customer.name.slice(0, 1).toUpperCase()}</div><div><strong>{customer.name}</strong><p>{customer.phone}</p></div><span className={`status-chip ${customer.blocked ? "negative" : "positive"}`}>{customer.blocked ? "Blocked" : "Active"}</span><dl><dt>Customer ID</dt><dd><CompactId value={customer.id} /></dd><dt>Verification</dt><dd>{customer.verificationLevel}</dd>{customer.blockedUntil && <><dt>Blocked until</dt><dd>{new Date(customer.blockedUntil).toLocaleString()}</dd></>}</dl>
          <label>Action reason</label><input value={reason} onChange={(e) => setReason(e.target.value)} placeholder="Required for account actions" /><label>Block expiry (optional)</label><input type="datetime-local" value={blockedUntil} onChange={(e) => setBlockedUntil(e.target.value)} /><div className="action-row"><button className="secondary-button" disabled={busy || !reason.trim()} onClick={() => customerAction("verification")}>Verify</button>{customer.blocked ? <button className="secondary-button" disabled={busy || !reason.trim()} onClick={() => customerAction("unblock")}>Unblock</button> : <button className="danger-button" disabled={busy || !reason.trim()} onClick={() => customerAction("block")}>Block account</button>}</div>
        </div>}
      </div>
    </section>
    <section className="panel full-panel customer-directory"><div className="panel-heading"><div><h2>Customer directory</h2><p>{directoryLoading ? "Loading accounts…" : `${directoryTotal} customer accounts`}</p></div><form className="input-row" onSubmit={searchDirectory}><input aria-label="Search customer accounts" value={directorySearch} onChange={(event) => setDirectorySearch(event.target.value)} placeholder="Name, phone, or customer ID" /><button className="secondary-button">Search</button></form></div>
      {directoryError && <Feedback message={directoryError} error />}
      {directory.length ? <div className="activity-list">{directory.map((item) => <article className="activity-row customer-directory-row" key={item.id}><span className="workspace-avatar">{item.name.slice(0, 1).toUpperCase()}</span><span className="activity-copy"><strong>{item.name}</strong><small>{item.phone} · {item.verificationLevel} · <CompactId value={item.id} /></small></span><span className={`status-chip ${item.blocked ? "negative" : "positive"}`}>{item.blocked ? "Blocked" : "Active"}</span><button className="text-button" type="button" onClick={() => { setCustomer(item); setCustomerPhone(item.phone); }}>Review</button></article>)}</div> : !directoryLoading && <p className="empty-hint">No customers match this search.</p>}
      <div className="pagination-row"><span>Page {directoryPage + 1} · {directoryTotal} accounts</span><div className="action-row"><button className="secondary-button" disabled={directoryPage === 0 || directoryLoading} onClick={() => { setDirectoryLoading(true); setDirectoryPage((page) => page - 1); }}>Previous</button><button className="secondary-button" disabled={(directoryPage + 1) * 15 >= directoryTotal || directoryLoading} onClick={() => { setDirectoryLoading(true); setDirectoryPage((page) => page + 1); }}>Next</button></div></div>
    </section>
    {message && <Feedback message={message} error={error} />}
  </>;
}
