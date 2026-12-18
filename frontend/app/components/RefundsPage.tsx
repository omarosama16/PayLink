"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import type { Payment } from "../types";
import { formatDate, money } from "../types";
import { apiRequest, jsonBody } from "../api/http";
import { Feedback, EmptyState } from "./Feedback";
import { CompactId } from "./CompactId";

type Refund = { id: string; paymentId: string; customerId: string; status: string; reason: string; requestedAt: string; reviewedAt: string | null };
const isStaffRole = (role: string) => role === "ADMIN" || role === "SUPPORT";

export function RefundsPage({ authorization, customerId, role, onDataChanged }: { authorization: string; customerId: string; role: string; onDataChanged: () => void }) {
  const [payments, setPayments] = useState<Payment[]>([]);
  const [refunds, setRefunds] = useState<Refund[]>([]);
  const [selectedPaymentId, setSelectedPaymentId] = useState("");
  const [reason, setReason] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busyId, setBusyId] = useState("");
  const [loading, setLoading] = useState(true);
  const staff = isStaffRole(role);

  const fetchData = useCallback(() => Promise.allSettled([
      apiRequest<Payment[]>("/api/payments/my", authorization),
      apiRequest<Refund[]>(staff ? "/api/refunds" : "/api/refunds/mine", authorization),
    ]), [authorization, staff]);

  const applyData = useCallback(([paymentResult, refundResult]: Awaited<ReturnType<typeof fetchData>>) => {
    if (paymentResult.status === "fulfilled") setPayments(paymentResult.value);
    if (refundResult.status === "fulfilled") setRefunds(refundResult.value);
    const failure = paymentResult.status === "rejected" ? paymentResult.reason : refundResult.status === "rejected" ? refundResult.reason : null;
    if (failure) {
      setMessage(failure instanceof Error ? failure.message : "Could not load refund activity.");
      setError(true);
    } else {
      setMessage("");
      setError(false);
    }
  }, []);

  useEffect(() => {
    let active = true;
    void fetchData().then((results) => { if (active) applyData(results); }).finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [applyData, fetchData]);

  async function reloadData() {
    setLoading(true);
    applyData(await fetchData());
    setLoading(false);
  }

  const eligiblePayments = payments.filter((payment) => payment.state === "Completed" && !refunds.some((refund) => refund.paymentId === payment.id));

  async function requestRefund(event: FormEvent) {
    event.preventDefault();
    const payment = payments.find((item) => item.id === selectedPaymentId);
    if (!payment || !customerId) return;
    setBusyId(payment.id);
    try {
      await apiRequest<Refund>(`/api/payments/${encodeURIComponent(payment.id)}/refund-requests`, authorization, {
        method: "POST", body: jsonBody({ customerId, reason }),
      });
      setSelectedPaymentId(""); setReason(""); setMessage("Refund request submitted."); setError(false);
      await reloadData();
      onDataChanged();
    } catch (cause) {
      setMessage(cause instanceof Error ? cause.message : "Could not submit the refund request."); setError(true);
    } finally { setBusyId(""); }
  }

  async function review(refund: Refund, action: "approve" | "reject") {
    setBusyId(refund.id);
    try {
      await apiRequest<Refund>(`/api/refunds/${refund.id}/${action}`, authorization, { method: "POST" });
      setMessage(action === "approve" ? "Refund approved." : "Refund rejected."); setError(false);
      await reloadData();
      onDataChanged();
    } catch (cause) {
      setMessage(cause instanceof Error ? cause.message : "Could not update this refund."); setError(true);
    } finally { setBusyId(""); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> REFUND WORKFLOW</div><h1>Refund <span>center</span></h1><p>{staff ? "Review refund requests and process them directly from the queue." : "View your refund requests and select a completed payment to request a refund."}</p></div></section>
    {message && <Feedback message={message} error={error} />}
    {!staff && <section className="panel full-panel"><div className="panel-heading"><div><h2>Eligible payments</h2><p>Select a completed payment from your account to request a refund</p></div><span className="history-count">{eligiblePayments.length} eligible</span></div>{eligiblePayments.length ? <div className="activity-list">{eligiblePayments.map((payment) => <article className="activity-row" key={payment.id}><span className="quick-icon purple-icon">↩</span><span className="activity-copy"><strong><CompactId value={payment.reference} /></strong><small>{formatDate(payment.history[payment.history.length - 1]?.occurredAt ?? "")}</small></span><strong>{money.format(payment.totalAmount)}</strong><button className="secondary-button" type="button" onClick={() => setSelectedPaymentId(payment.id)}>{selectedPaymentId === payment.id ? "Selected" : "Request refund"}</button></article>)}</div> : <EmptyState icon="receipt" title={loading ? "Loading completed payments" : "No eligible payments"} description="Completed payments that do not already have a refund request will appear here." />}
      {selectedPaymentId && <form className="form-stack refund-request-form" onSubmit={requestRefund}><label htmlFor="refund-reason">Reason for refund</label><textarea id="refund-reason" required value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Tell us why you are requesting a refund" /><button className="primary-button" disabled={!!busyId || !authorization || !customerId}>{busyId ? "Submitting…" : "Submit refund request"}</button></form>}
    </section>}
    <section className="panel full-panel"><div className="panel-heading"><div><h2>{staff ? "Refund queue" : "Your refund requests"}</h2><p>{staff ? "Requests awaiting a decision and recent outcomes" : "Status updates for your refund requests"}</p></div><span className="history-count">{refunds.length} records</span></div>{refunds.length ? <div className="activity-list">{refunds.map((refund) => <article className="activity-row refund-activity-row" key={refund.id}><span className="quick-icon purple-icon">↩</span><span className="activity-copy"><strong>Payment <CompactId value={refund.paymentId} /></strong><small>{formatDate(refund.requestedAt)} · {refund.reason}</small></span><span className={`status-chip ${refund.status === "COMPLETED" || refund.status === "APPROVED" ? "positive" : refund.status === "REJECTED" ? "negative" : "pending"}`}>{refund.status}</span>{staff && refund.status === "REQUESTED" && <span className="action-row"><button className="primary-button" disabled={!!busyId} onClick={() => void review(refund, "approve")}>Approve</button><button className="danger-button" disabled={!!busyId} onClick={() => void review(refund, "reject")}>Reject</button></span>}</article>)}</div> : <EmptyState icon="receipt" title={loading ? "Loading refund activity" : "No refund requests"} description={staff ? "New customer requests will appear in this queue." : "Refund requests you submit will appear here."} />}</section>
  </>;
}
