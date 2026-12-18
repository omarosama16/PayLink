import type { LedgerEntry } from "../types";
import { formatDate, money } from "../types";
import { EmptyState } from "./Feedback";
import { Icon } from "./Icon";
import { CompactId } from "./CompactId";

const labels: Record<string, string> = { TOP_UP: "Wallet top-up", HOLD: "Payment hold", RELEASE_HOLD: "Hold released", DEBIT: "Bill payment", REFUND: "Refund", COMMISSION: "Agent commission", FEE_INCOME: "Service fee" };
const tone = (type: string) => ["TOP_UP", "RELEASE_HOLD", "REFUND", "COMMISSION"].includes(type) ? "positive" : type === "HOLD" ? "pending" : "negative";

export function LedgerTable({ entries }: { entries: LedgerEntry[] }) {
  if (!entries.length) return <EmptyState icon="receipt" title="No transactions yet" description="Wallet activity will appear here when it is recorded." />;
  return <div className="table-scroll"><table className="data-table ledger-data-table">
    <thead><tr><th>Transaction</th><th>Reference</th><th>Date</th><th>Amount</th><th>Status</th></tr></thead>
    <tbody>{entries.map((entry) => <tr key={entry.id}>
      <td className="ledger-transaction-cell"><span className={`row-icon ${tone(entry.type)}`}><Icon name={entry.type === "TOP_UP" ? "plus" : entry.type === "HOLD" ? "clock" : "receipt"} size={16} /></span><strong>{labels[entry.type] ?? entry.type}</strong></td>
      <td><CompactId value={entry.reference} /></td>
      <td className="muted-cell">{formatDate(entry.createdAt)}</td>
      <td className={`amount-cell ${tone(entry.type)}`}>{entry.amount < 0 || ["HOLD", "DEBIT"].includes(entry.type) ? "−" : "+"}{money.format(Math.abs(entry.amount))}</td>
      <td><span className={`status-chip ${tone(entry.type)}`}>{entry.type === "HOLD" ? "Held" : "Recorded"}</span></td>
    </tr>)}</tbody>
  </table></div>;
}
