"use client";

import { useState, type FormEvent } from "react";
import type { Payment } from "../types";
import { formatDate, money, readError } from "../types";
import { EmptyState, Feedback } from "./Feedback";
import { Icon } from "./Icon";

const states: Record<string, string> = { Initiated: "Initiated", FundsHeld: "Funds held", SentToBiller: "Sent to biller", Completed: "Completed", Failed: "Failed", Unknown: "Pending review", Rejected: "Rejected", Refunded: "Refunded" };

function PaymentDetails({ payment }: { payment: Payment }) {
  const successful = ["Completed", "Refunded"].includes(payment.state);
  const uncertain = payment.state === "Unknown";
  return <section className="payment-result"><div className="panel payment-summary"><div className="payment-topline"><div><span className="metric-label">Payment reference</span><code>{payment.reference}</code></div><span className={`status-chip ${successful ? "positive" : uncertain ? "pending" : "negative"}`}>{states[payment.state] ?? payment.state}</span></div><div className="payment-amounts"><div><small>Bill amount</small><strong>{money.format(payment.amount)}</strong></div><div><small>Service fee</small><strong>{money.format(payment.fee)}</strong></div><div className="total-amount"><small>Total</small><strong>{money.format(payment.totalAmount)}</strong></div></div>{payment.outcomeReason && <div className="outcome-reason"><Icon name="alert" size={16} />{payment.outcomeReason}</div>}</div>
    <div className="panel history-panel"><div className="panel-heading"><div><h2>Payment history</h2><p>Recorded status changes in order</p></div><span className="history-count">{payment.history.length} steps</span></div>{payment.history.length === 0 ? <EmptyState icon="clock" title="No status history" description="No status changes have been recorded for this payment." /> : <ol className="timeline">{payment.history.map((item, index) => <li key={item.id} className="timeline-item"><span className={`timeline-marker ${index === payment.history.length - 1 ? "current" : ""}`}><Icon name={index === payment.history.length - 1 ? "check" : "clock"} size={14} /></span><div className="timeline-copy"><strong>{states[item.toState] ?? item.toState}</strong><small>{item.fromState ? `${states[item.fromState] ?? item.fromState} → ` : ""}{item.event}</small></div><time>{formatDate(item.occurredAt)}</time></li>)}</ol>}</div></section>;
}

export function PaymentsPage({ authorization }: { authorization: string }) {
  const [reference, setReference] = useState("");
  const [payment, setPayment] = useState<Payment | null>(null);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState("");

  async function search(event: FormEvent) {
    event.preventDefault();
    if (!reference.trim()) { setMessage("Enter a payment reference."); return; }
    setLoading(true); setMessage(""); setPayment(null);
    try {
      const response = await fetch(`/backend/api/payments/${encodeURIComponent(reference.trim())}`, { cache: "no-store", headers: authorization ? { Authorization: authorization } : {} });
      if (!response.ok) throw new Error(await readError(response));
      setPayment(await response.json() as Payment);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not find the payment."); }
    finally { setLoading(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> PAYMENT TRACKING</div><h1>Find a <span>payment</span></h1><p>Check its current status, amount breakdown, and recorded history.</p></div></section>
    <section className="panel payment-search-panel"><form className="form-stack" onSubmit={search}><label htmlFor="payment-reference">Payment reference</label><div className="input-row"><input id="payment-reference" value={reference} onChange={(event) => setReference(event.target.value)} placeholder="e.g. PL-…" dir="ltr" autoComplete="off" /><button className="primary-button" disabled={loading}>{loading ? "Searching…" : <><Icon name="search" size={17} /> Find payment</>}</button></div></form>{message && <Feedback message={message} error />}</section>
    {payment ? <PaymentDetails payment={payment} /> : !message && <div className="payment-placeholder"><span className="placeholder-icon"><Icon name="search" size={25} /></span><strong>Enter a payment reference</strong><p>The amount, current status, and payment history will appear here.</p></div>}
  </>;
}
