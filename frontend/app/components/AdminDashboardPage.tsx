"use client";

import { useEffect, useState } from "react";
import { apiRequest } from "../api/http";
import { formatDate, money, type Section } from "../types";
import { CompactId } from "./CompactId";
import { EmptyState, Feedback } from "./Feedback";
import { Icon } from "./Icon";

type Dashboard = {
  summary: {
    businessDate: string; customerCount: number; agentCount: number; activeAgentCount: number;
    activeBillerCount: number; activeServiceCount: number; paymentsToday: number;
    completedPaymentsToday: number; completedVolumeToday: number; pendingPayments: number;
    openRefunds: number; feesEarnedToday: number; availableWalletFunds: number; heldWalletFunds: number;
    paymentStatesToday: Record<string, number>;
  };
  recentPayments: Array<{ id: string; reference: string; state: string; amount: number; fee: number; totalAmount: number; createdAt: string; customerId: string; customerName: string; customerPhone: string; billerName: string; serviceName: string }>;
  recentBillInquiries: Array<{ id: string; billReference: string; accountReference: string; customerName: string; amount: number; fee: number; totalAmount: number; requestedBy: string; createdAt: string; billerName: string; serviceName: string; paymentReference: string | null; paymentState: string | null }>;
  recentCustomers: Array<{ id: string; name: string; phone: string; verificationLevel: string; blocked: boolean; createdAt: string }>;
  recentAudit: Array<{ id: string; actorRole: string; action: string; targetEntity: string; targetId: string | null; reason: string; createdAt: string }>;
};

function Metric({ label, value, helper, tone }: { label: string; value: string; helper: string; tone: string }) {
  return <article className="metric-card"><div className={`metric-icon ${tone}`}><Icon name={tone === "blue" ? "grid" : tone === "purple" ? "clock" : tone === "cyan" ? "receipt" : "wallet"} size={19} /></div><span className="metric-label">{label}</span><strong className="metric-value">{value}</strong><small>{helper}</small></article>;
}

function stateTone(state: string) {
  return state === "Completed" ? "positive" : ["Failed", "Rejected", "Refunded"].includes(state) ? "negative" : "pending";
}

export function AdminDashboardPage({ authorization, navigate }: { authorization: string; navigate: (section: Section) => void }) {
  const [data, setData] = useState<Dashboard | null>(null);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    void apiRequest<Dashboard>("/api/admin/dashboard", authorization)
      .then((result) => { if (active) { setData(result); setMessage(""); } })
      .catch((cause) => { if (active) setMessage(cause instanceof Error ? cause.message : "Could not load the platform dashboard."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [authorization]);

  const summary = data?.summary;
  return <>
    <section className="welcome-row"><div><div className="eyebrow"><span className="eyebrow-line" /> PLATFORM OPERATIONS</div><h1>PayLink <span>overview</span></h1><p>Platform-wide customers, payments, wallet exposure, and bill activity.</p></div><div className="date-pill"><Icon name="clock" size={16} /> Cairo business date · {summary?.businessDate ?? "Loading"}</div></section>
    {message && <Feedback message={message} error />}
    {summary && <>
      <section className="metrics-grid admin-metrics"><Metric label="Customers" value={String(summary.customerCount)} helper="Registered customer accounts" tone="blue" /><Metric label="Payments today" value={String(summary.paymentsToday)} helper={`${summary.completedPaymentsToday} completed`} tone="purple" /><Metric label="Paid volume today" value={money.format(summary.completedVolumeToday)} helper="Completed payment totals" tone="cyan" /><Metric label="Pending payments" value={String(summary.pendingPayments)} helper="Awaiting provider outcome" tone="green" /><Metric label="Open refunds" value={String(summary.openRefunds)} helper="Waiting for review" tone="purple" /><Metric label="Fees earned today" value={money.format(summary.feesEarnedToday)} helper="Net ledger fee entries" tone="green" /></section>
      <section className="metrics-grid admin-metrics"><Metric label="Available wallet funds" value={money.format(summary.availableWalletFunds)} helper="Across customer and agent wallets" tone="blue" /><Metric label="Held wallet funds" value={money.format(summary.heldWalletFunds)} helper="Across active payment holds" tone="purple" /><Metric label="Active agents" value={`${summary.activeAgentCount} / ${summary.agentCount}`} helper="Active / registered" tone="cyan" /><Metric label="Active services" value={String(summary.activeServiceCount)} helper={`${summary.activeBillerCount} active billers`} tone="green" /></section>
      <section className="dashboard-grid"><div className="panel transactions-panel"><div className="panel-heading"><div><h2>Latest platform payments</h2><p>Most recent activity across all customers</p></div><button className="text-button" onClick={() => navigate("payments")}>Open payments <Icon name="chevron" size={15} /></button></div>
        {data.recentPayments.length ? <div className="activity-list">{data.recentPayments.slice(0, 8).map((payment) => <article className="activity-row admin-payment-row" key={payment.id}><span className="quick-icon purple-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong><CompactId value={payment.reference} /></strong><small>{payment.customerName} · {payment.billerName} / {payment.serviceName}</small></span><span className={`status-chip ${stateTone(payment.state)}`}>{payment.state}</span><strong>{money.format(payment.totalAmount)}</strong></article>)}</div> : <EmptyState icon="receipt" title="No platform payments" description="Payment activity will appear here when transactions are created." />}
      </div><div className="panel quick-panel"><div className="panel-heading"><div><h2>Payment states today</h2><p>Created on the Cairo business date</p></div></div>{Object.entries(summary.paymentStatesToday).length ? Object.entries(summary.paymentStatesToday).map(([state, count]) => <div className="quote-detail" key={state}><span>{state}</span><strong>{count}</strong></div>) : <p className="empty-hint">No payments today.</p>}<button className="quick-action" onClick={() => navigate("customers")}><span className="quick-icon blue-icon"><Icon name="search" size={18} /></span><span><strong>Customer directory</strong><small>Search accounts and review status</small></span><Icon name="chevron" size={16} /></button><button className="quick-action" onClick={() => navigate("invoices")}><span className="quick-icon purple-icon"><Icon name="receipt" size={18} /></span><span><strong>Bill inquiry history</strong><small>Review provider quotes</small></span><Icon name="chevron" size={16} /></button></div></section>
      <section className="dashboard-grid"><div className="panel transactions-panel"><div className="panel-heading"><div><h2>Recent bill inquiries</h2><p>Quotes requested across the platform</p></div><button className="text-button" onClick={() => navigate("invoices")}>All inquiries <Icon name="chevron" size={15} /></button></div>{data.recentBillInquiries.length ? <div className="activity-list">{data.recentBillInquiries.map((inquiry) => <article className="activity-row admin-inquiry-row" key={inquiry.id}><span className="quick-icon cyan-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong><CompactId value={inquiry.billReference} /></strong><small>{inquiry.customerName || inquiry.requestedBy} · {inquiry.billerName} / {inquiry.serviceName} · Account {inquiry.accountReference}</small></span><span className={`status-chip ${inquiry.paymentState ? stateTone(inquiry.paymentState) : "pending"}`}>{inquiry.paymentState ?? "Quote issued"}</span><strong>{money.format(inquiry.totalAmount)}</strong></article>)}</div> : <EmptyState icon="receipt" title="No bill inquiries yet" description="Provider quote history will appear here." />}</div>
        <div className="panel quick-panel"><div className="panel-heading"><div><h2>Latest customers</h2><p>Recently created accounts</p></div><button className="text-button" onClick={() => navigate("customers")}>Directory <Icon name="chevron" size={15} /></button></div>{data.recentCustomers.map((customer) => <div className="activity-row admin-customer-row" key={customer.id}><span className="workspace-avatar">{customer.name.slice(0, 1).toUpperCase()}</span><span className="activity-copy"><strong>{customer.name}</strong><small>{customer.phone} · {customer.verificationLevel}</small></span><span className={`status-chip ${customer.blocked ? "negative" : "positive"}`}>{customer.blocked ? "Blocked" : "Active"}</span></div>)}</div></section>
      <section className="panel full-panel"><div className="panel-heading"><div><h2>Recent audit activity</h2><p>Administrative and financial events</p></div><button className="text-button" onClick={() => navigate("operations")}>Operations <Icon name="chevron" size={15} /></button></div>{data.recentAudit.length ? <div className="activity-list">{data.recentAudit.map((entry) => <div className="activity-row admin-audit-row" key={entry.id}><span className="activity-copy"><strong>{entry.action.replaceAll("_", " ")}</strong><small>{entry.actorRole} · {entry.targetEntity}{entry.reason ? ` · ${entry.reason}` : ""}</small></span><time>{formatDate(entry.createdAt)}</time></div>)}</div> : <EmptyState icon="clock" title="No audit activity" description="Recorded platform actions will appear here." />}</section>
    </>}
    {!summary && loading && <section className="metrics-grid admin-metrics">{[0, 1, 2, 3].map((item) => <article className="metric-card" key={item}><span className="metric-label">Loading platform metrics</span><strong className="metric-value">—</strong><small>Connecting to PayLink services</small></article>)}</section>}
  </>;
}
