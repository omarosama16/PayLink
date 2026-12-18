"use client";

import { useState, type FormEvent } from "react";
import { apiRequest, jsonBody } from "../api/http";
import { money } from "../types";
import { Feedback } from "./Feedback";
import { FeeRulesEditor, type FeeRule } from "./FeeRulesEditor";
import { CompactId } from "./CompactId";

type Report = { date: string; paymentCount: number; feesEarned: number; commissionsPaid: number; failuresByBiller: Record<string, number> };
type FeeConfig = { dailyLimits: Record<string, number>; minSinglePaymentAmount: number; maxSinglePaymentAmount: number; commissionRate: number; velocityPaymentThreshold: number; velocityWindow: string; velocityBlockDuration: string; promotionBillerCode: string | null; activePromotionStart: string | null; activePromotionEnd: string | null; feeRules: FeeRule[] };
type Reconciliation = { id: string; generatedAt: string; matchedCount: number; unmatchedCount: number; discrepancyCount: number; discrepancies: Array<{ paymentReference: string; settlementReference: string; payLinkState: string; settlementState: string; description: string }> };
type SettlementRecord = { billerReference: string; paymentReference: string; amount: string; settlementStatus: string };

export function OperationsPage({ authorization }: { authorization: string }) {
  const [date, setDate] = useState(() => new Intl.DateTimeFormat("en-CA", { timeZone: "Africa/Cairo", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date()));
  const [report, setReport] = useState<Report | null>(null);
  const [config, setConfig] = useState<FeeConfig | null>(null);
  const [feeForm, setFeeForm] = useState({ basicDailyLimit: "", verifiedDailyLimit: "", minSinglePaymentAmount: "", maxSinglePaymentAmount: "", commissionRate: "", velocityPaymentThreshold: "", velocityWindowSeconds: "", velocityBlockMinutes: "", promotionBillerCode: "", activePromotionStart: "", activePromotionEnd: "", reason: "" });
  const [billerCode, setBillerCode] = useState("NETCO");
  const [records, setRecords] = useState<SettlementRecord[]>([{ billerReference: "", paymentReference: "", amount: "", settlementStatus: "PAID" }]);
  const [reconciliation, setReconciliation] = useState<Reconciliation | null>(null);
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);

  async function loadReport(event?: FormEvent) {
    event?.preventDefault(); setBusy(true); setMessage("");
    try { setReport(await apiRequest<Report>(`/api/admin/reports/daily?date=${date}`, authorization)); setError(false); }
    catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not load report."); setError(true); }
    finally { setBusy(false); }
  }
  async function loadFees() {
    setBusy(true); setMessage("");
    try {
      const loaded = await apiRequest<FeeConfig>("/api/admin/fee-configuration", authorization);
      setConfig(loaded);
      setFeeForm({ basicDailyLimit: String(loaded.dailyLimits.BASIC ?? ""), verifiedDailyLimit: String(loaded.dailyLimits.VERIFIED ?? ""), minSinglePaymentAmount: String(loaded.minSinglePaymentAmount), maxSinglePaymentAmount: String(loaded.maxSinglePaymentAmount), commissionRate: String(loaded.commissionRate), velocityPaymentThreshold: String(loaded.velocityPaymentThreshold), velocityWindowSeconds: String(parseDuration(loaded.velocityWindow)), velocityBlockMinutes: String(parseDuration(loaded.velocityBlockDuration) / 60), promotionBillerCode: loaded.promotionBillerCode ?? "", activePromotionStart: toLocalDateTime(loaded.activePromotionStart), activePromotionEnd: toLocalDateTime(loaded.activePromotionEnd), reason: "" });
      setMessage("Fee settings loaded."); setError(false);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not load fee settings."); setError(true); }
    finally { setBusy(false); }
  }
  async function saveFees(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const payload = { basicDailyLimit: Number(feeForm.basicDailyLimit), verifiedDailyLimit: Number(feeForm.verifiedDailyLimit), minSinglePaymentAmount: Number(feeForm.minSinglePaymentAmount), maxSinglePaymentAmount: Number(feeForm.maxSinglePaymentAmount), commissionRate: Number(feeForm.commissionRate), velocityPaymentThreshold: Number(feeForm.velocityPaymentThreshold), velocityWindowSeconds: Number(feeForm.velocityWindowSeconds), velocityBlockMinutes: Number(feeForm.velocityBlockMinutes), promotionBillerCode: feeForm.promotionBillerCode.trim() || null, activePromotionStart: feeForm.activePromotionStart ? new Date(feeForm.activePromotionStart).toISOString() : null, activePromotionEnd: feeForm.activePromotionEnd ? new Date(feeForm.activePromotionEnd).toISOString() : null, feeRules: config?.feeRules ?? [], reason: feeForm.reason };
      const saved = await apiRequest<FeeConfig>("/api/admin/fee-configuration", authorization, { method: "PUT", body: jsonBody(payload) });
      setConfig(saved); setMessage("Fee and limit settings saved."); setError(false);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not save fee settings."); setError(true); }
    finally { setBusy(false); }
  }
  async function exportBatch() {
    setBusy(true); setMessage("");
    try {
      const csv = await apiRequest<string>(`/api/biller-batches/netco?date=${date}`, authorization);
      const link = document.createElement("a"); link.href = URL.createObjectURL(new Blob([csv], { type: "text/csv" })); link.download = `netco-${date}.csv`; link.click(); URL.revokeObjectURL(link.href); setMessage("NetCo batch downloaded."); setError(false);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not export batch."); setError(true); }
    finally { setBusy(false); }
  }
  async function reconcile(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const payload = { billerCode, settlementDate: date, records: records.filter((row) => row.paymentReference.trim()).map((row) => ({ ...row, amount: Number(row.amount) })) };
      setReconciliation(await apiRequest<Reconciliation>("/api/reconciliation/settlement-files", authorization, { method: "POST", body: jsonBody(payload) })); setMessage("Settlement reconciliation completed."); setError(false);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not reconcile settlement."); setError(true); }
    finally { setBusy(false); }
  }
  function updateRecord(index: number, key: keyof SettlementRecord, value: string) {
    setRecords((current) => current.map((row, rowIndex) => rowIndex === index ? { ...row, [key]: value } : row));
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> ADMINISTRATION</div><h1>Operations &amp; <span>controls</span></h1><p>Review payment performance, manage platform limits, and reconcile provider settlements.</p></div></section>
    <section className="operations-toolbar panel"><div><strong>Operations date</strong><small>Reports and settlement batches use Cairo business date</small></div><input type="date" value={date} onChange={(e) => setDate(e.target.value)} /><button className="secondary-button" onClick={() => void loadReport()} disabled={busy}>Load report</button><button className="secondary-button" onClick={() => void exportBatch()} disabled={busy}>Download NetCo CSV</button></section>
    <section className="metrics-grid operations-metrics">{[["Payments processed", report ? String(report.paymentCount) : "—", "Selected business date"], ["Fees earned", report ? money.format(report.feesEarned) : "—", "Platform revenue"], ["Commissions paid", report ? money.format(report.commissionsPaid) : "—", "Agent commissions"]].map(([label, value, helper]) => <article key={label} className="metric-card"><span className="metric-label">{label}</span><strong className="metric-value">{value}</strong><small>{helper}</small></article>)}</section>
    {report && <section className="panel operations-panel"><div className="panel-heading"><div><h2>Daily payment report</h2><p>{report.date}</p></div></div>{Object.keys(report.failuresByBiller).length ? Object.entries(report.failuresByBiller).map(([biller, count]) => <div className="quote-detail" key={biller}><span>Failures · {biller}</span><strong>{count}</strong></div>) : <p className="empty-hint">No failed payments reported by biller.</p>}</section>}
    <section className="wallet-tools-grid"><div className="panel operations-panel"><div className="panel-heading"><div><h2>Fee and payment limits</h2><p>Configure limits, fee strategies, and promotions</p></div><button className="text-button" onClick={() => void loadFees()} disabled={busy}>Load current settings</button></div>{config && <form className="form-stack" onSubmit={saveFees}><div className="form-two-columns"><div><label>Basic daily limit (EGP)</label><input type="number" min="0" step="0.01" value={feeForm.basicDailyLimit} onChange={(e) => setFeeForm({ ...feeForm, basicDailyLimit: e.target.value })} /></div><div><label>Verified daily limit (EGP)</label><input type="number" min="0" step="0.01" value={feeForm.verifiedDailyLimit} onChange={(e) => setFeeForm({ ...feeForm, verifiedDailyLimit: e.target.value })} /></div><div><label>Minimum payment (EGP)</label><input type="number" min="0" step="0.01" value={feeForm.minSinglePaymentAmount} onChange={(e) => setFeeForm({ ...feeForm, minSinglePaymentAmount: e.target.value })} /></div><div><label>Maximum payment (EGP)</label><input type="number" min="0" step="0.01" value={feeForm.maxSinglePaymentAmount} onChange={(e) => setFeeForm({ ...feeForm, maxSinglePaymentAmount: e.target.value })} /></div><div><label>Commission rate</label><input type="number" min="0" max="1" step="0.001" value={feeForm.commissionRate} onChange={(e) => setFeeForm({ ...feeForm, commissionRate: e.target.value })} /></div><div><label>Velocity payment threshold</label><input type="number" min="1" value={feeForm.velocityPaymentThreshold} onChange={(e) => setFeeForm({ ...feeForm, velocityPaymentThreshold: e.target.value })} /></div><div><label>Velocity window (seconds)</label><input type="number" min="1" value={feeForm.velocityWindowSeconds} onChange={(e) => setFeeForm({ ...feeForm, velocityWindowSeconds: e.target.value })} /></div><div><label>Block duration (minutes)</label><input type="number" min="1" value={feeForm.velocityBlockMinutes} onChange={(e) => setFeeForm({ ...feeForm, velocityBlockMinutes: e.target.value })} /></div><div><label>Promotional biller</label><input value={feeForm.promotionBillerCode} onChange={(e) => setFeeForm({ ...feeForm, promotionBillerCode: e.target.value.toUpperCase() })} placeholder="No active promotion" /></div><div><label>Promotion starts</label><input type="datetime-local" value={feeForm.activePromotionStart} onChange={(e) => setFeeForm({ ...feeForm, activePromotionStart: e.target.value })} /></div><div><label>Promotion ends</label><input type="datetime-local" value={feeForm.activePromotionEnd} onChange={(e) => setFeeForm({ ...feeForm, activePromotionEnd: e.target.value })} /></div></div><FeeRulesEditor rules={config.feeRules ?? []} onChange={(feeRules) => setConfig({ ...config, feeRules })} /><label>Reason for update</label><input required value={feeForm.reason} onChange={(e) => setFeeForm({ ...feeForm, reason: e.target.value })} /><button className="primary-button" disabled={busy}>Save configuration</button></form>}{!config && <p className="empty-hint">Load the active configuration to edit its limits.</p>}</div>
      <div className="panel operations-panel"><div className="panel-heading"><div><h2>Settlement reconciliation</h2><p>Compare provider settlement records with PayLink payments</p></div></div><form className="form-stack" onSubmit={reconcile}><label>Biller code</label><input required value={billerCode} onChange={(e) => setBillerCode(e.target.value.toUpperCase())} /><div className="settlement-record-header"><strong>Settlement records</strong><button type="button" className="text-button" onClick={() => setRecords([...records, { billerReference: "", paymentReference: "", amount: "", settlementStatus: "PAID" }])}>Add row +</button></div>{records.map((row, index) => <div className="settlement-record" key={index}><input aria-label="Biller reference" placeholder="Provider ref" value={row.billerReference} onChange={(e) => updateRecord(index, "billerReference", e.target.value)} /><input aria-label="Payment reference" placeholder="PayLink ref" value={row.paymentReference} onChange={(e) => updateRecord(index, "paymentReference", e.target.value)} /><input aria-label="Amount" type="number" min="0" step="0.01" placeholder="Amount" value={row.amount} onChange={(e) => updateRecord(index, "amount", e.target.value)} /><select aria-label="Settlement status" value={row.settlementStatus} onChange={(e) => updateRecord(index, "settlementStatus", e.target.value)}><option>PAID</option><option>FAILED</option><option>PENDING</option></select></div>)}<button className="primary-button" disabled={busy}>Run reconciliation</button></form>
        {reconciliation && <div className="reconciliation-result"><div className="reconciliation-stats"><span><strong>{reconciliation.matchedCount}</strong> matched</span><span><strong>{reconciliation.unmatchedCount}</strong> unmatched</span><span><strong>{reconciliation.discrepancyCount}</strong> discrepancies</span></div>{reconciliation.discrepancies.map((item, index) => <div className="quote-detail" key={`${item.paymentReference}-${index}`}><span><CompactId value={item.paymentReference || "Unmatched"} /><small>{item.description}</small></span><strong>{item.settlementState}</strong></div>)}</div>}
      </div>
    </section>
    {message && <Feedback message={message} error={error} />}
  </>;
}

function parseDuration(value: string) {
  const match = value.match(/PT(?:(\d+)H)?(?:(\d+)M)?(?:(\d+)S)?/);
  if (!match) return 0;
  return Number(match[1] ?? 0) * 3600 + Number(match[2] ?? 0) * 60 + Number(match[3] ?? 0);
}

function toLocalDateTime(value: string | null) {
  if (!value) return "";
  const date = new Date(value);
  const local = new Date(date.getTime() - date.getTimezoneOffset() * 60_000);
  return local.toISOString().slice(0, 16);
}
