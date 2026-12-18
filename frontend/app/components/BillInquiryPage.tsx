"use client";

import { useEffect, useRef, useState, type FormEvent } from "react";
import { apiRequest, jsonBody } from "../api/http";
import { money } from "../types";
import { Feedback } from "./Feedback";
import { CompactId } from "./CompactId";

type Biller = { id: string; code: string; name: string };
type Service = { id: string; name: string; category: string; requiredFields: string[]; minAmount: number; maxAmount: number; active: boolean };
type Quote = { inquiryId: string; billReference: string; customerName: string; amount: number; fee: number; totalAmount: number; details: Record<string, string> };
type Payment = { id: string; reference: string; state: string; amount: number; fee: number; totalAmount: number };

export function BillInquiryPage({ authorization, customerId, role, terminalId, initialSelection, onDataChanged }: { authorization: string; customerId: string; role: string; terminalId: string; initialSelection: { billerCode: string; serviceId: string } | null; onDataChanged: () => void }) {
  const [billers, setBillers] = useState<Biller[]>([]);
  const [billerId, setBillerId] = useState("");
  const [services, setServices] = useState<Service[]>([]);
  const [serviceId, setServiceId] = useState("");
  const [accountReference, setAccountReference] = useState("");
  const [payingCustomerId, setPayingCustomerId] = useState(customerId);
  const [agentTerminalId, setAgentTerminalId] = useState(terminalId);
  const [fields, setFields] = useState<Record<string, string>>({});
  const [quote, setQuote] = useState<Quote | null>(null);
  const [payment, setPayment] = useState<Payment | null>(null);
  const [idempotencyKey, setIdempotencyKey] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);
  const paymentInFlight = useRef(false);

  useEffect(() => { void apiRequest<Biller[]>("/api/billers", authorization).then((items) => { setBillers(items); const matchingBiller = items.find((item) => item.code === initialSelection?.billerCode); if (matchingBiller) setBillerId(matchingBiller.id); }).catch((cause) => { setMessage(cause instanceof Error ? cause.message : "Could not load billers."); setError(true); }); }, [authorization, initialSelection]);
  useEffect(() => {
    const biller = billers.find((item) => item.id === billerId);
    if (!biller) return;
    let active = true;
    void apiRequest<Service[]>(`/api/billers/${encodeURIComponent(biller.code)}/services`, authorization)
      .then((items) => { if (active) { const activeServices = items.filter((service) => service.active); setServices(activeServices); setServiceId(activeServices.some((service) => service.id === initialSelection?.serviceId) ? initialSelection!.serviceId : ""); } })
      .catch((cause) => { if (active) { setMessage(cause instanceof Error ? cause.message : "Could not load services."); setError(true); } });
    return () => { active = false; };
  }, [billerId, billers, authorization, initialSelection]);

  async function inquire(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage(""); setQuote(null); setPayment(null); setIdempotencyKey("");
    try {
      const result = await apiRequest<Quote>("/api/bill-inquiries", authorization, { method: "POST", body: jsonBody({ serviceId, accountReference, fields }) });
      setQuote(result); setIdempotencyKey(crypto.randomUUID()); setError(false);
    }
    catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not retrieve this bill."); setError(true); }
    finally { setBusy(false); }
  }

  async function payBill() {
    if (!quote || !idempotencyKey || payment || paymentInFlight.current) return;
    paymentInFlight.current = true;
    setBusy(true); setMessage("");
    try {
      setPayment(await apiRequest<Payment>("/api/payments", authorization, { method: "POST", body: jsonBody({ customerId: role === "ADMIN" || role === "SUPPORT" || role === "AGENT" ? payingCustomerId : customerId, serviceId, amount: quote.amount, idempotencyKey, accountReference, fields, agentTerminalId: role === "AGENT" ? terminalId : agentTerminalId || null, billInquiryId: quote.inquiryId }) }));
      setError(false); setMessage("Payment has been submitted.");
      onDataChanged();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not start the payment."); setError(true); }
    finally { paymentInFlight.current = false; setBusy(false); }
  }

  const selectedService = services.find((service) => service.id === serviceId);
  const accountReferenceField = selectedService?.requiredFields.find((field) => /(account|subscriber|meter|reference)/i.test(field));
  const canSelectCustomer = role === "ADMIN" || role === "SUPPORT" || role === "AGENT";
  function invalidateQuote() { setQuote(null); setPayment(null); setIdempotencyKey(""); }
  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> BILLING WORKSPACE</div><h1>Bill <span>inquiry</span></h1><p>Retrieve a customer bill and review the amount and service fee before payment.</p></div></section>
    <section className="billing-layout"><div className="panel billing-form-panel"><div className="panel-heading"><div><h2>Find a bill</h2><p>Choose a provider and enter the reference printed on the bill</p></div></div><form className="form-stack" onSubmit={inquire}><label>Biller</label><select required value={billerId} onChange={(e) => { const next = e.target.value; setBillerId(next); setServices([]); setServiceId(""); setFields({}); setAccountReference(""); invalidateQuote(); }}><option value="">Select a provider</option>{billers.map((biller) => <option value={biller.id} key={biller.id}>{biller.name} ({biller.code})</option>)}</select><label>Service</label><select required value={serviceId} onChange={(e) => { setServiceId(e.target.value); setFields({}); setAccountReference(""); invalidateQuote(); }} disabled={!services.length}><option value="">Select a service</option>{services.map((service) => <option value={service.id} key={service.id}>{service.name} · {service.category}</option>)}</select>{selectedService && <small className="field-hint">Amount range: {money.format(selectedService.minAmount)} – {money.format(selectedService.maxAmount)}</small>}{!accountReferenceField && <><label>Account / customer reference</label><input required value={accountReference} onChange={(e) => { setAccountReference(e.target.value); invalidateQuote(); }} dir="ltr" placeholder="Enter the reference printed on the bill" /></>}{selectedService?.requiredFields.map((field) => <div key={field}><label>{field}</label><input required value={fields[field] ?? ""} onChange={(e) => { const value = e.target.value; setFields((current) => ({ ...current, [field]: value })); if (field === accountReferenceField) setAccountReference(value); invalidateQuote(); }} dir="ltr" placeholder={`Enter ${field}`} /></div>)}<button className="primary-button" disabled={busy || !authorization}>{busy ? "Checking bill…" : "Retrieve bill"}</button></form>{!authorization && <Feedback message="Sign in with a customer, agent, or staff account to inquire about a bill." />}{message && <Feedback message={message} error={error} />}</div>
      <div className="panel bill-quote-panel"><div className="panel-heading"><div><h2>Bill summary</h2><p>Review the quote returned by the provider</p></div><span className="live-tag"><i /> QUOTE</span></div>{quote ? <><div className="quote-customer"><span className="profile-avatar">{quote.customerName?.slice(0, 1) ?? "B"}</span><div><strong>{quote.customerName || "Customer"}</strong><small>Bill reference <CompactId value={quote.billReference} /></small></div></div><div className="quote-lines"><div><span>Bill amount</span><strong>{money.format(quote.amount)}</strong></div><div><span>Service fee</span><strong>{money.format(quote.fee)}</strong></div><div className="quote-total"><span>Total due</span><strong>{money.format(quote.totalAmount)}</strong></div></div>{Object.entries(quote.details ?? {}).map(([key, value]) => <div className="quote-detail" key={key}><span>{key}</span><strong>{value}</strong></div>)}<div className="pay-quote-form">{canSelectCustomer && <><label>Paying customer ID</label><input value={payingCustomerId} onChange={(e) => setPayingCustomerId(e.target.value)} placeholder="Customer UUID" dir="ltr" /></>}{(role === "ADMIN" || role === "SUPPORT") && <><label>Agent terminal <span className="label-unit">Optional</span></label><input value={agentTerminalId} onChange={(e) => setAgentTerminalId(e.target.value)} placeholder="Select an agent terminal" dir="ltr" /></>}{payment && <div className="payment-created"><span className={`status-chip ${payment.state === "Completed" ? "positive" : payment.state === "Unknown" ? "pending" : "negative"}`}>{payment.state}</span><span>Payment reference <CompactId value={payment.reference} /></span><strong>{money.format(payment.totalAmount)}</strong></div>}<button className="primary-button full-button" disabled={busy || !!payment || !authorization || !idempotencyKey || !(canSelectCustomer ? payingCustomerId : customerId).trim() || (role === "AGENT" && !terminalId)} onClick={() => void payBill()}>{busy ? "Processing…" : payment ? "Payment submitted" : "Continue to payment"}</button></div></> : <div className="quote-empty"><span>⌕</span><strong>No bill selected</strong><p>Bill details and the payable total will appear here.</p></div>}</div></section>
  </>;
}
