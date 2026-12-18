"use client";

import { useEffect, useState } from "react";
import { apiRequest } from "../api/http";
import type { Payment, Section } from "../types";
import { formatDate, money } from "../types";
import { CompactId } from "./CompactId";
import { EmptyState, Feedback } from "./Feedback";
import { Icon } from "./Icon";

type Refund = { id: string; paymentId: string; customerId: string; status: string; reason: string; requestedAt: string; reviewedAt: string | null };
type Customer = { id: string; name: string; phone: string; verificationLevel: string; blocked: boolean; createdAt: string };
type CustomerPage = { customers: Customer[]; total: number };

function Metric({ label, value, helper, tone }: { label: string; value: string; helper: string; tone: string }) {
  const icon = tone === "purple" ? "clock" : tone === "cyan" ? "receipt" : "search";
  return <article className="metric-card"><div className={`metric-icon ${tone}`}><Icon name={icon} size={19} /></div><span className="metric-label">{label}</span><strong className="metric-value">{value}</strong><small>{helper}</small></article>;
}

export function SupportDashboardPage({ authorization, navigate }: { authorization: string; navigate: (section: Section) => void }) {
  const [payments, setPayments] = useState<Payment[]>([]);
  const [refunds, setRefunds] = useState<Refund[]>([]);
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [customerCount, setCustomerCount] = useState(0);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    const requests = [
      apiRequest<Payment[]>("/api/payments/my", authorization),
      apiRequest<Refund[]>("/api/refunds", authorization),
      apiRequest<CustomerPage>("/api/admin/customers?page=0&size=6", authorization),
    ] as const;
    void Promise.allSettled(requests).then(([paymentResult, refundResult, customerResult]) => {
      if (!active) return;
      const errors: string[] = [];
      if (paymentResult.status === "fulfilled") setPayments(paymentResult.value);
      else errors.push("payments");
      if (refundResult.status === "fulfilled") setRefunds(refundResult.value);
      else errors.push("refund queue");
      if (customerResult.status === "fulfilled") {
        setCustomers(customerResult.value.customers);
        setCustomerCount(customerResult.value.total);
      } else errors.push("customer directory");
      setMessage(errors.length ? `Could not load ${errors.join(", ")}.` : "");
    }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [authorization]);

  const pendingRefunds = refunds.filter((refund) => refund.status === "REQUESTED");
  return <>
    <section className="welcome-row"><div><div className="eyebrow"><span className="eyebrow-line" /> CUSTOMER SUPPORT</div><h1>Support <span>overview</span></h1><p>Review refund requests, customer accounts, and recent payment activity.</p></div><div className="date-pill"><Icon name="clock" size={16} /> Support workspace</div></section>
    {message && <Feedback message={message} error />}
    <section className="metrics-grid support-metrics">
      <Metric label="Refunds to review" value={String(pendingRefunds.length)} helper="Customer requests awaiting a decision" tone="purple" />
      <Metric label="Customer accounts" value={String(customerCount)} helper="Accounts available to support" tone="blue" />
      <Metric label="Recent payments" value={String(payments.length)} helper="Latest platform records loaded" tone="cyan" />
    </section>
    <section className="dashboard-grid support-dashboard-grid">
      <div className="panel transactions-panel"><div className="panel-heading"><div><h2>Refunds awaiting review</h2><p>Open a request and decide from the refund queue</p></div><button className="text-button" onClick={() => navigate("refunds")}>Refund center <Icon name="chevron" size={15} /></button></div>
        {pendingRefunds.length ? <div className="activity-list">{pendingRefunds.slice(0, 6).map((refund) => <article className="activity-row support-refund-row" key={refund.id}><span className="quick-icon purple-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong>Payment <CompactId value={refund.paymentId} /></strong><small>{refund.reason} · {formatDate(refund.requestedAt)}</small></span><span className="status-chip pending">Needs review</span></article>)}</div> : <EmptyState icon="check" title={loading ? "Loading refund queue" : "No requests need review"} description="New refund requests will appear here." />}
      </div>
      <div className="panel quick-panel support-quick-panel"><div className="panel-heading"><div><h2>Support actions</h2><p>Common customer care tasks</p></div></div>
        <button className="quick-action" onClick={() => navigate("customers")}><span className="quick-icon blue-icon"><Icon name="search" size={18} /></span><span><strong>Find a customer</strong><small>Review account status and access</small></span><Icon name="chevron" size={16} /></button>
        <button className="quick-action" onClick={() => navigate("refunds")}><span className="quick-icon purple-icon"><Icon name="receipt" size={18} /></span><span><strong>Review refunds</strong><small>{pendingRefunds.length} waiting for a decision</small></span><Icon name="chevron" size={16} /></button>
        <button className="quick-action" onClick={() => navigate("inquiry")}><span className="quick-icon cyan-icon"><Icon name="search" size={18} /></span><span><strong>Assist with a bill</strong><small>Retrieve a quote before payment</small></span><Icon name="chevron" size={16} /></button>
      </div>
    </section>
    <section className="dashboard-grid support-dashboard-grid">
      <div className="panel transactions-panel"><div className="panel-heading"><div><h2>Recent platform payments</h2><p>Latest payment records across PayLink</p></div><button className="text-button" onClick={() => navigate("payments")}>Payment activity <Icon name="chevron" size={15} /></button></div>
        {payments.length ? <div className="activity-list">{payments.slice(0, 7).map((payment) => <article className="activity-row support-payment-row" key={payment.id}><span className="quick-icon purple-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong><CompactId value={payment.reference} /></strong><small>{payment.history.length ? formatDate(payment.history[payment.history.length - 1].occurredAt) : "Payment record"}</small></span><span className={`status-chip ${payment.state === "Completed" ? "positive" : payment.state === "Unknown" || payment.state === "Initiated" ? "pending" : "negative"}`}>{payment.state}</span><strong>{money.format(payment.totalAmount)}</strong></article>)}</div> : <EmptyState icon="receipt" title={loading ? "Loading payment activity" : "No payments available"} description="Recent platform payments will appear here." />}
      </div>
      <div className="panel quick-panel support-customers-panel"><div className="panel-heading"><div><h2>Recently added customers</h2><p>Quick access to account reviews</p></div><button className="text-button" onClick={() => navigate("customers")}>Directory <Icon name="chevron" size={15} /></button></div>
        {customers.length ? customers.map((customer) => <article className="activity-row admin-customer-row" key={customer.id}><span className="workspace-avatar">{customer.name.slice(0, 1).toUpperCase()}</span><span className="activity-copy"><strong>{customer.name}</strong><small>{customer.phone} · {customer.verificationLevel}</small></span><span className={`status-chip ${customer.blocked ? "negative" : "positive"}`}>{customer.blocked ? "Blocked" : "Active"}</span></article>) : <EmptyState icon="search" title={loading ? "Loading customers" : "No customers found"} description="Customer accounts will appear here." />}
      </div>
    </section>
  </>;
}
