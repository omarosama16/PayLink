"use client";

import { useEffect, useState, type FormEvent } from "react";
import { apiRequest } from "../api/http";
import { formatDate, money } from "../types";
import { CompactId } from "./CompactId";
import { EmptyState, Feedback } from "./Feedback";

type Inquiry = { id: string; billReference: string; accountReference: string; customerName: string | null; amount: number; fee: number; totalAmount: number; requestedBy: string; createdAt: string; billerName: string; serviceName: string; paymentReference: string | null; paymentState: string | null };
type InquiryPage = { inquiries: Inquiry[]; page: number; size: number; total: number };

export function AdminInvoicesPage({ authorization }: { authorization: string }) {
  const [data, setData] = useState<InquiryPage | null>(null);
  const [search, setSearch] = useState("");
  const [appliedSearch, setAppliedSearch] = useState("");
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [message, setMessage] = useState("");

  useEffect(() => {
    let active = true;
    const query = new URLSearchParams({ search: appliedSearch, page: String(page), size: "25" });
    void apiRequest<InquiryPage>(`/api/admin/bill-inquiries?${query}`, authorization)
      .then((result) => { if (active) { setData(result); setMessage(""); } })
      .catch((cause) => { if (active) setMessage(cause instanceof Error ? cause.message : "Could not load bill history."); })
      .finally(() => { if (active) setLoading(false); });
    return () => { active = false; };
  }, [authorization, appliedSearch, page]);

  function submit(event: FormEvent) { event.preventDefault(); const nextSearch = search.trim(); if (nextSearch !== appliedSearch || page !== 0) setLoading(true); setPage(0); setAppliedSearch(nextSearch); }
  const totalPages = data ? Math.max(1, Math.ceil(data.total / data.size)) : 1;

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> PLATFORM BILLING RECORDS</div><h1>Bill inquiry <span>history</span></h1><p>Provider quotes requested across PayLink, with the bill reference, customer, and quoted total.</p></div></section>
    <section className="panel full-panel"><div className="panel-heading"><div><h2>All bill inquiries</h2><p>{data ? `${data.total} recorded quotes` : "Loading recorded quotes"}</p></div><form className="input-row" onSubmit={submit}><input aria-label="Search bill inquiry history" value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Bill reference, account, or customer" /><button className="secondary-button">Search</button></form></div>
      {message && <Feedback message={message} error />}
      {data?.inquiries.length ? <div className="table-scroll"><table className="data-table admin-inquiries-table"><thead><tr><th>Bill / customer</th><th>Provider / service</th><th>Account reference</th><th>Payment</th><th>Requested by</th><th>Quoted total</th><th>Date</th></tr></thead><tbody>{data.inquiries.map((item) => <tr key={item.id}><td><strong><CompactId value={item.billReference} /></strong><small>{item.customerName || "Customer not named by provider"}</small></td><td><strong>{item.billerName}</strong><small>{item.serviceName}</small></td><td><CompactId value={item.accountReference} /></td><td>{item.paymentReference ? <><span className={`status-chip ${item.paymentState === "Completed" ? "positive" : item.paymentState === "Unknown" ? "pending" : "negative"}`}>{item.paymentState}</span><small><CompactId value={item.paymentReference} /></small></> : <span className="status-chip pending">Quote issued</span>}</td><td>{item.requestedBy}</td><td><strong>{money.format(item.totalAmount)}</strong><small>{money.format(item.amount)} + {money.format(item.fee)} fee</small></td><td>{formatDate(item.createdAt)}</td></tr>)}</tbody></table></div> : <EmptyState icon="receipt" title={loading ? "Loading bill history" : "No bill inquiries found"} description={message || "Quotes saved after successful provider inquiries will appear here."} />}
      <div className="pagination-row"><span>{data ? `Page ${page + 1} of ${totalPages}` : ""}</span><div className="action-row"><button className="secondary-button" disabled={page <= 0 || loading} onClick={() => { setLoading(true); setPage((current) => current - 1); }}>Previous</button><button className="secondary-button" disabled={!data || page + 1 >= totalPages || loading} onClick={() => { setLoading(true); setPage((current) => current + 1); }}>Next</button></div></div>
    </section>
  </>;
}
