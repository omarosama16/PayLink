"use client";

import { useState, type FormEvent } from "react";
import type { Wallet } from "../types";
import { readError } from "../types";
import { Feedback, EmptyState } from "./Feedback";
import { Icon } from "./Icon";
import { LedgerTable } from "./LedgerTable";

export function WalletPage({ wallet, customerId, setCustomerId, setWallet, authorization }: { wallet: Wallet | null; customerId: string; setCustomerId: (id: string) => void; setWallet: (wallet: Wallet | null) => void; authorization: string }) {
  const [loading, setLoading] = useState(false);
  const [topUpAmount, setTopUpAmount] = useState("");
  const [topUpLoading, setTopUpLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);

  async function loadWallet(event?: FormEvent) {
    event?.preventDefault();
    if (!customerId.trim()) { setMessage("Enter a customer ID first."); setError(true); return; }
    setLoading(true); setMessage("");
    try {
      const response = await fetch(`/backend/api/wallets/${encodeURIComponent(customerId.trim())}`, { cache: "no-store", headers: authorization ? { Authorization: authorization } : {} });
      if (!response.ok) throw new Error(await readError(response));
      setWallet(await response.json() as Wallet); setMessage("Wallet data refreshed."); setError(false);
    } catch (cause) { setWallet(null); setMessage(cause instanceof Error ? cause.message : "Could not reach the service."); setError(true); }
    finally { setLoading(false); }
  }

  async function submitTopUp(event: FormEvent) {
    event.preventDefault();
    const amount = Number(topUpAmount);
    if (!wallet || !customerId.trim()) { setMessage("Load a wallet before topping it up."); setError(true); return; }
    if (!Number.isFinite(amount) || amount < 0.01) { setMessage("Enter an amount greater than zero."); setError(true); return; }
    setTopUpLoading(true); setMessage("");
    try {
      const response = await fetch(`/backend/api/wallets/${encodeURIComponent(customerId.trim())}/top-ups`, { method: "POST", headers: { "Content-Type": "application/json", ...(authorization ? { Authorization: authorization } : {}) }, body: JSON.stringify({ amount, reference: `TOPUP-${crypto.randomUUID()}` }) });
      if (!response.ok) throw new Error(await readError(response));
      setTopUpAmount(""); setMessage("Top-up recorded successfully."); setError(false);
      await loadWallet();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not complete the top-up."); setError(true); }
    finally { setTopUpLoading(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> WALLET ACCOUNT</div><h1>Your <span>wallet</span></h1><p>Review balances and recorded transactions for a customer.</p></div></section>
    <section className="wallet-tools-grid"><div className="panel wallet-load-panel"><div className="panel-heading"><div><h2>Wallet details</h2><p>Load the wallet for an existing customer</p></div><span className="panel-symbol"><Icon name="wallet" /></span></div><form onSubmit={loadWallet} className="form-stack"><label htmlFor="customer-id">Customer ID</label><div className="input-row"><input id="customer-id" value={customerId} onChange={(event) => setCustomerId(event.target.value)} placeholder="xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx" dir="ltr" autoComplete="off" /><button className="primary-button" disabled={loading}>{loading ? "Loading…" : "Load wallet"}</button></div><small className="field-hint">Enter a valid UUID for a customer in the database.</small></form>{message && <Feedback message={message} error={error} />}{wallet && <div className="wallet-id"><span>Wallet ID</span><code>{wallet.id}</code></div>}</div>
      <div className="panel topup-panel"><div className="panel-heading"><div><h2>Test top-up</h2><p>Adds a TOP_UP entry to the wallet ledger</p></div><span className="panel-symbol symbol-green"><Icon name="plus" /></span></div><form onSubmit={submitTopUp} className="form-stack"><label htmlFor="topup-amount">Top-up amount <span className="label-unit">Egyptian pounds</span></label><div className="amount-input"><input id="topup-amount" type="number" min="0.01" step="0.01" inputMode="decimal" value={topUpAmount} onChange={(event) => setTopUpAmount(event.target.value)} placeholder="0.00" dir="ltr" /><span>EGP</span></div><button className="primary-button full-button" disabled={topUpLoading || !wallet}>{topUpLoading ? "Recording…" : "Confirm top-up"}<Icon name="arrow" size={16} /></button><small className="field-hint">This is a test operation. It does not charge a real card.</small></form></div></section>
    <section className="panel full-panel"><div className="panel-heading"><div><h2>Wallet ledger</h2><p>{wallet ? `${wallet.entries.length} recorded transactions` : "Load a wallet to view its transactions"}</p></div><span className="live-tag"><i /> LEDGER</span></div>{wallet ? <LedgerTable entries={wallet.entries} /> : <EmptyState icon="receipt" title="No wallet data" description="Enter a customer ID above to load wallet activity." />}</section>
  </>;
}
