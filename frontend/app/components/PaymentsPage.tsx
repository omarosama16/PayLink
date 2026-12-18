"use client";

import { useEffect, useState, type FormEvent } from "react";
import type { Payment } from "../types";
import { formatDate, money } from "../types";
import { EmptyState, Feedback } from "./Feedback";
import { Icon } from "./Icon";
import { apiRequest, jsonBody } from "../api/http";
import { CompactId } from "./CompactId";

type Biller = { id: string; code: string; name: string };
type Service = { id: string; name: string; category: string; requiredFields: string[]; minAmount: number; maxAmount: number; active: boolean };

const states: Record<string, string> = { Initiated: "Initiated", FundsHeld: "Funds held", SentToBiller: "Sent to biller", Completed: "Completed", Failed: "Failed", Unknown: "Pending review", Rejected: "Rejected", Refunded: "Refunded" };

function PaymentDetails({ payment }: { payment: Payment }) {
  const successful = ["Completed", "Refunded"].includes(payment.state);
  const uncertain = payment.state === "Unknown";
  return <section className="payment-result"><div className="panel payment-summary"><div className="payment-topline"><div><span className="metric-label">Payment reference</span><CompactId value={payment.reference} /></div><span className={`status-chip ${successful ? "positive" : uncertain ? "pending" : "negative"}`}>{states[payment.state] ?? payment.state}</span></div><div className="payment-amounts"><div><small>Bill amount</small><strong>{money.format(payment.amount)}</strong></div><div><small>Service fee</small><strong>{money.format(payment.fee)}</strong></div><div className="total-amount"><small>Total</small><strong>{money.format(payment.totalAmount)}</strong></div></div>{payment.outcomeReason && <div className="outcome-reason"><Icon name="alert" size={16} />{payment.outcomeReason}</div>}</div>
    <div className="panel history-panel"><div className="panel-heading"><div><h2>Payment history</h2><p>Recorded status changes in order</p></div><span className="history-count">{payment.history.length} steps</span></div>{payment.history.length === 0 ? <EmptyState icon="clock" title="No status history" description="No status changes have been recorded for this payment." /> : <ol className="timeline">{payment.history.map((item, index) => <li key={item.id} className="timeline-item"><span className={`timeline-marker ${index === payment.history.length - 1 ? "current" : ""}`}><Icon name={index === payment.history.length - 1 ? "check" : "clock"} size={14} /></span><div className="timeline-copy"><strong>{states[item.toState] ?? item.toState}</strong><small>{item.fromState ? `${states[item.fromState] ?? item.fromState} → ` : ""}{item.event}</small></div><time>{formatDate(item.occurredAt)}</time></li>)}</ol>}</div></section>;
}

export function PaymentsPage({ authorization, customerId, role, terminalId, onDataChanged, onStartBillPayment }: { authorization: string; customerId: string; role: string; terminalId: string; onDataChanged: () => void; onStartBillPayment: () => void }) {
  const [billers, setBillers] = useState<Biller[]>([]);
  const [billerCode, setBillerCode] = useState("");
  const [services, setServices] = useState<Service[]>([]);
  const [createForm, setCreateForm] = useState({ customerId, serviceId: "", amount: "", accountReference: "", agentTerminalId: terminalId });
  const [fields, setFields] = useState<Record<string, string>>({});
  const [createdReference, setCreatedReference] = useState("");
  const [createMessage, setCreateMessage] = useState("");
  const [createError, setCreateError] = useState(false);
  const [creating, setCreating] = useState(false);
  const [payments, setPayments] = useState<Payment[]>([]);
  const [payment, setPayment] = useState<Payment | null>(null);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    void apiRequest<Payment[]>("/api/payments/my", authorization)
      .then((items) => { if (active) { setPayments(items); setPayment(items[0] ?? null); } })
      .catch((cause: unknown) => { if (active) setMessage(cause instanceof Error ? cause.message : "Could not load your payments."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [authorization, role]);

  useEffect(() => {
    if (role === "CUSTOMER") return;
    let active = true;
    void apiRequest<Biller[]>("/api/billers", authorization)
      .then((items) => { if (active) { setBillers(items); if (items.length) setBillerCode(items[0].code); } })
      .catch(() => { /* Catalog dropdown is optional if UUID is pasted manually. */ });
    return () => { active = false; };
  }, [authorization, role]);

  useEffect(() => {
    if (!billerCode) return;
    let active = true;
    void apiRequest<Service[]>(`/api/billers/${encodeURIComponent(billerCode)}/services`, authorization)
      .then((items) => {
        if (!active) return;
        const activeServices = items.filter((service) => service.active);
        setServices(activeServices);
        if (activeServices.length > 0) {
          setCreateForm((prev) => ({ ...prev, serviceId: activeServices[0].id }));
        }
      })
      .catch(() => { if (active) setServices([]); });
    return () => { active = false; };
  }, [billerCode, authorization]);

  const selectedService = services.find((service) => service.id === createForm.serviceId);
  const canSelectCustomer = role === "ADMIN" || role === "SUPPORT" || role === "AGENT";

  async function createPayment(event: FormEvent) {
    event.preventDefault(); setCreating(true); setCreateMessage(""); setCreatedReference("");
    try {
      const payloadFields: Record<string, string> = { ...fields };
      if (selectedService) {
        for (const reqField of selectedService.requiredFields) {
          if (!payloadFields[reqField]?.trim() && createForm.accountReference.trim()) {
            payloadFields[reqField] = createForm.accountReference.trim();
          }
        }
      }
      const result = await apiRequest<Payment>("/api/payments", authorization, {
        method: "POST",
        body: jsonBody({
          customerId: canSelectCustomer ? createForm.customerId : customerId,
          serviceId: createForm.serviceId,
          amount: Number(createForm.amount),
          idempotencyKey: crypto.randomUUID(),
          accountReference: createForm.accountReference,
          fields: payloadFields,
          agentTerminalId: role === "AGENT" ? terminalId : createForm.agentTerminalId || null,
        }),
      });
      setCreatedReference(result.reference);
      setPayment(result);
      const updatedPayments = await apiRequest<Payment[]>("/api/payments/my", authorization).catch(() => [result]);
      setPayments(updatedPayments);
      onDataChanged();
      setCreateMessage(`Payment created with status ${result.state}.`);
      setCreateError(false);
    } catch (cause) {
      setCreateMessage(cause instanceof Error ? cause.message : "Could not create payment.");
      setCreateError(true);
    } finally {
      setCreating(false);
    }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> PAYMENT ACTIVITY</div><h1>{role === "CUSTOMER" ? <>Your <span>payments</span></> : <>Payments <span>workspace</span></>}</h1><p>{role === "CUSTOMER" ? "Your payment history and current status." : "Review platform payment activity and current statuses."}</p></div>{role !== "AGENT" && <button className="primary-button" type="button" onClick={onStartBillPayment}>{role === "CUSTOMER" ? "Pay a bill" : "Start assisted payment"} <Icon name="arrow" size={16} /></button>}</section>
    {role === "AGENT" && <>
    <section className="panel payment-search-panel payment-create-panel"><div className="panel-heading"><div><h2>Pay a bill</h2><p>Choose a biller and service, then confirm the account reference and amount.</p></div></div>
      <form className="form-stack payment-create-form" onSubmit={createPayment}>
        <div className="form-two-columns">
          {canSelectCustomer ? <div><label>Customer ID</label><input required value={createForm.customerId} onChange={(e) => setCreateForm({ ...createForm, customerId: e.target.value })} placeholder="Customer UUID" dir="ltr" /></div> : <input type="hidden" value={customerId} />}
          <div><label>Biller</label><select required value={billerCode} onChange={(e) => { const next = e.target.value; setBillerCode(next); setCreateForm((prev) => ({ ...prev, serviceId: "" })); if (!next) setServices([]); }}><option value="">Select a biller</option>{billers.map((b) => <option key={b.id} value={b.code}>{b.name}</option>)}</select></div>
          <div><label>Service</label><select required value={createForm.serviceId} onChange={(e) => setCreateForm({ ...createForm, serviceId: e.target.value })} disabled={!services.length}><option value="">{services.length ? "Select a service" : "No services available"}</option>{services.map((s) => <option key={s.id} value={s.id}>{s.name} ({s.category})</option>)}</select></div>
          <div><label>Amount (EGP)</label><input required type="number" min="0.01" step="0.01" value={createForm.amount} onChange={(e) => setCreateForm({ ...createForm, amount: e.target.value })} /></div>
          <div><label>Account reference</label><input required value={createForm.accountReference} onChange={(e) => setCreateForm({ ...createForm, accountReference: e.target.value })} placeholder="e.g. ACC-100 or FAIL-100" /></div>
          {selectedService?.requiredFields.map((field) => (
            <div key={field}><label>{field}</label><input required value={fields[field] ?? ""} onChange={(e) => setFields({ ...fields, [field]: e.target.value })} placeholder={`Enter ${field}`} /></div>
          ))}
          <div className="form-submit"><button className="primary-button" disabled={creating || !authorization || (!canSelectCustomer && !customerId) || (canSelectCustomer && !createForm.customerId) || (role === "AGENT" && !terminalId)}>{creating ? "Processing…" : "Start payment"}<Icon name="arrow" size={16} /></button></div>
        </div>
      </form>
      {!authorization && <Feedback message="Sign in with a customer, agent, or admin account to start a payment." />}
      {createMessage && <Feedback message={createMessage} error={createError} />}
      {createdReference && <span className="created-reference">Payment created <CompactId value={createdReference} /></span>}
    </section>
    </>}
    <section className="panel full-panel"><div className="panel-heading"><div><h2>{role === "CUSTOMER" ? "Your payments" : "Recent platform payments"}</h2><p>{role === "CUSTOMER" ? "Payments for your account, loaded automatically" : "Latest payments across PayLink"}</p></div><span className="history-count">{payments.length} records</span></div>{message && <Feedback message={message} error />}{payments.length ? <div className="activity-list">{payments.map((item) => <div className={`activity-row ${payment?.id === item.id ? "is-selected" : ""}`} key={item.id} role="button" tabIndex={0} onClick={() => setPayment(item)} onKeyDown={(event) => { if (event.key === "Enter" || event.key === " ") setPayment(item); }}><span className="quick-icon purple-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong><CompactId value={item.reference} /></strong><small>{item.history.length ? formatDate(item.history[item.history.length - 1].occurredAt) : "Payment"}</small></span><span className={`status-chip ${item.state === "Completed" ? "positive" : item.state === "Unknown" ? "pending" : "negative"}`}>{item.state}</span><strong>{money.format(item.totalAmount)}</strong></div>)}</div> : <div className="payment-placeholder"><span className="placeholder-icon"><Icon name="receipt" size={25} /></span><strong>{loading ? "Loading payments" : "No payments yet"}</strong><p>{loading ? "Payment activity is being loaded." : role === "CUSTOMER" ? "New payments will appear here automatically." : "PayLink payment activity will appear here."}</p></div>}</section>
    {payment && <PaymentDetails payment={payment} />}
  </>;
}
