"use client";

import { useState, type FormEvent } from "react";
import type { Wallet } from "../types";
import { apiRequest, jsonBody } from "../api/http";
import { Feedback, EmptyState } from "./Feedback";
import { Icon } from "./Icon";
import { LedgerTable } from "./LedgerTable";
import { CompactId } from "./CompactId";

export function WalletPage({ wallet, walletLoading = false, walletLoadError = "", customerId, setCustomerId, setWallet, authorization, role }: {
  wallet: Wallet | null;
  walletLoading?: boolean;
  walletLoadError?: string;
  customerId: string;
  setCustomerId: (id: string) => void;
  setWallet: (wallet: Wallet | null) => void;
  authorization: string;
  role: string;
}) {
  const canSelectCustomer = role === "ADMIN" || role === "SUPPORT";
  const [customerPhone, setCustomerPhone] = useState("");
  const [refreshing, setRefreshing] = useState(false);
  const [topUpAmount, setTopUpAmount] = useState("");
  const [topUpLoading, setTopUpLoading] = useState(false);
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);

  async function refreshWallet(event?: FormEvent) {
    event?.preventDefault();
    if (!customerPhone.trim()) { setMessage("Enter the customer's phone number to find their wallet."); setError(true); return; }
    setRefreshing(true); setMessage("");
    try {
      const customer = await apiRequest<{ id: string }>(`/api/customers/by-phone?phone=${encodeURIComponent(customerPhone.trim())}`, authorization);
      const loadedWallet = await apiRequest<Wallet>(`/api/wallets/${encodeURIComponent(customer.id)}`, authorization);
      setCustomerId(customer.id);
      setWallet(loadedWallet);
      setMessage("Customer wallet loaded."); setError(false);
    } catch (cause) {
      setMessage(cause instanceof Error ? cause.message : "Could not refresh the wallet."); setError(true);
    } finally { setRefreshing(false); }
  }

  async function submitTopUp(event: FormEvent) {
    event.preventDefault();
    const amount = Number(topUpAmount);
    if (!wallet || !customerId.trim()) { setMessage("Sign in and wait for the wallet to load before topping up."); setError(true); return; }
    if (!Number.isFinite(amount) || amount < 0.01) { setMessage("Enter an amount greater than zero."); setError(true); return; }
    setTopUpLoading(true); setMessage("");
    try {
      await apiRequest(`/api/wallets/${encodeURIComponent(customerId.trim())}/top-ups`, authorization, {
        method: "POST", body: jsonBody({ amount, reference: `TOPUP-${crypto.randomUUID()}` }),
      });
      setTopUpAmount(""); setMessage("Top-up recorded successfully."); setError(false);
      await refreshWallet();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not complete the top-up."); setError(true); }
    finally { setTopUpLoading(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> WALLET ACCOUNT</div><h1>{canSelectCustomer ? <>Customer <span>wallet</span></> : <>Your <span>wallet</span></>}</h1><p>{canSelectCustomer ? "Select a customer account to review its balance and transaction history." : "Your balance and transaction history load automatically after sign-in."}</p></div></section>
    <section className={`wallet-tools-grid ${canSelectCustomer ? "" : "wallet-customer-layout"}`}>
      <div className="panel wallet-load-panel"><div className="panel-heading"><div><h2>Wallet details</h2><p>{wallet ? "Your wallet is up to date" : "Waiting for your account wallet"}</p></div><span className="panel-symbol"><Icon name="wallet" /></span></div>
        {canSelectCustomer ? <form onSubmit={refreshWallet} className="form-stack"><label htmlFor="customer-phone">Customer phone</label><div className="input-row"><input id="customer-phone" value={customerPhone} onChange={(event) => setCustomerPhone(event.target.value)} placeholder="+201…" dir="ltr" autoComplete="tel" /><button className="secondary-button" disabled={refreshing || walletLoading || !customerPhone.trim()}>{refreshing ? "Loading…" : "Find wallet"}</button></div><small className="field-hint">Find the account by the phone number registered to it.</small></form> : <p className="field-hint">Your wallet is linked to your account and loads automatically.</p>}
        {walletLoading && <p className="field-hint">Loading balance and ledger…</p>}{walletLoadError && !message && <Feedback message={walletLoadError} error />}{message && <Feedback message={message} error={error} />}{wallet && <div className="wallet-id"><span>Wallet</span><CompactId value={wallet.id} /></div>}
      </div>
      {canSelectCustomer && <div className="panel topup-panel"><div className="panel-heading"><div><h2>Test wallet credit</h2><p>Record a development ledger entry</p></div><span className="panel-symbol symbol-green"><Icon name="plus" /></span></div><form onSubmit={submitTopUp} className="form-stack"><label htmlFor="topup-amount">Credit amount <span className="label-unit">Egyptian pounds</span></label><div className="amount-input"><input id="topup-amount" type="number" min="0.01" step="0.01" inputMode="decimal" value={topUpAmount} onChange={(event) => setTopUpAmount(event.target.value)} placeholder="0.00" dir="ltr" /><span>EGP</span></div><button className="primary-button full-button" disabled={topUpLoading || walletLoading || !wallet}>{topUpLoading ? "Recording…" : "Record credit"}<Icon name="arrow" size={16} /></button><small className="field-hint">Development operation only; no real payment is collected.</small></form></div>}
    </section>
    <section className="panel full-panel"><div className="panel-heading"><div><h2>Wallet ledger</h2><p>{wallet ? `${wallet.entries.length} recorded transactions` : walletLoading ? "Loading transaction history…" : "Transaction history appears automatically"}</p></div><span className="live-tag"><i /> LEDGER</span></div>{wallet ? <LedgerTable entries={wallet.entries} /> : <EmptyState icon="receipt" title={walletLoading ? "Loading your wallet" : "No wallet data yet"} description={walletLoadError || "Sign in to load your balance and wallet activity automatically."} />}</section>
  </>;
}
