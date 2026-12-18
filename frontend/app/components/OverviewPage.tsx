import type { Payment, Wallet, Section } from "../types";
import { formatDate, money } from "../types";
import { EmptyState } from "./Feedback";
import { Icon } from "./Icon";
import { LedgerTable } from "./LedgerTable";
import { CompactId } from "./CompactId";

function Metric({ icon, label, value, helper, tone }: { icon: string; label: string; value: string; helper: string; tone: string }) {
  return <article className="metric-card"><div className={`metric-icon ${tone}`}><Icon name={icon} size={19} /></div><span className="metric-label">{label}</span><strong className="metric-value">{value}</strong><small>{helper}</small></article>;
}

export function OverviewPage({ wallet, payments = [], userName, role = "", walletLoading = false, walletLoadError = "", dashboardError = "", navigate }: {
  wallet: Wallet | null;
  payments?: Payment[];
  userName?: string;
  role?: string;
  walletLoading?: boolean;
  walletLoadError?: string;
  dashboardError?: string;
  navigate: (section: Section) => void;
}) {
  const staff = role === "ADMIN" || role === "SUPPORT";
  const walletHint = wallet ? `Held balance ${money.format(wallet.heldBalance)}`
    : walletLoading ? (staff ? "Loading selected customer wallet" : "Loading your account activity")
      : walletLoadError || (staff ? "Select a customer in Wallet to view their balance" : "Your wallet balance is not available right now");

  return <>
    <section className="welcome-row"><div><div className="eyebrow"><span className="eyebrow-line" /> {staff ? "OPERATIONS WORKSPACE" : "PAYMENTS WORKSPACE"}</div><h1>{userName ? <>Welcome back, <span>{userName}</span></> : <>Welcome to <span>PayLink</span></>}</h1><p>{staff ? "Monitor platform activity and open operational tools." : "Your balance, transactions, and payment activity in one place."}</p></div><div className="date-pill"><Icon name="clock" size={16} /> Payment operations</div></section>
    <section className="wallet-banner"><div className="banner-content"><div className="banner-label"><span className="banner-icon"><Icon name="wallet" size={17} /></span> {staff ? "Selected customer wallet" : "Available wallet balance"}</div><div className="banner-amount">{wallet ? money.format(wallet.availableBalance) : walletLoading ? "Loading..." : "--"}</div><div className="banner-footnote">{walletHint}</div></div><div className="banner-decoration decoration-one" /><div className="banner-decoration decoration-two" /><div className="banner-action"><span className="banner-orbit"><Icon name="arrow" size={21} /></span><button onClick={() => navigate("wallet")}>{staff ? "Select wallet" : "View wallet"} <Icon name="chevron" size={15} /></button></div></section>
    <section className="metrics-grid"><Metric icon="wallet" label={staff ? "Selected wallet balance" : "Available balance"} value={wallet ? money.format(wallet.availableBalance) : walletLoading ? "Loading..." : "--"} helper={wallet?.currency ?? (staff ? "Customer wallet" : "Wallet currency")} tone="blue" /><Metric icon="clock" label="Held balance" value={wallet ? money.format(wallet.heldBalance) : walletLoading ? "Loading..." : "--"} helper="Payments currently in progress" tone="purple" /><Metric icon="receipt" label="Wallet transactions" value={wallet ? String(wallet.entries.length) : walletLoading ? "Loading..." : "--"} helper="Recorded ledger entries" tone="cyan" /></section>
    <section className="dashboard-grid"><div className="panel transactions-panel"><div className="panel-heading"><div><h2>{staff ? "Selected wallet activity" : "Recent wallet activity"}</h2><p>{staff ? "Latest movements for the selected customer" : "Latest balance movements"}</p></div><button className="text-button" onClick={() => navigate("wallet")}>{staff ? "Select wallet" : "View wallet"} <Icon name="chevron" size={15} /></button></div>{wallet ? <LedgerTable entries={wallet.entries.slice(0, 5)} /> : <EmptyState icon="wallet" title={walletLoading ? "Loading wallet activity" : staff ? "Select a customer wallet" : "Wallet activity unavailable"} description={walletLoadError || (staff ? "Choose a customer from Wallet to review their balance and transactions." : "Your balance and transactions will appear here.")} />}</div>
      <div className="panel quick-panel"><div className="panel-heading"><div><h2>Quick actions</h2><p>{staff ? "Operations shortcuts" : "Account shortcuts"}</p></div></div><button className="quick-action" onClick={() => navigate("wallet")}><span className="quick-icon blue-icon"><Icon name="wallet" size={19} /></span><span><strong>{staff ? "Select customer wallet" : "View wallet"}</strong><small>Balance and transaction activity</small></span><Icon name="chevron" size={16} /></button><button className="quick-action" onClick={() => navigate("inquiry")}><span className="quick-icon purple-icon"><Icon name="receipt" size={19} /></span><span><strong>{staff ? "Start assisted payment" : "Pay a bill"}</strong><small>Get a bill quote before paying</small></span><Icon name="chevron" size={16} /></button><div className="service-note"><span className="service-note-mark"><Icon name="check" size={14} /></span><span><strong>{staff ? "Platform activity" : "Account activity"}</strong><small>{staff ? "Recent platform payments are available below" : "Balance and payments update automatically"}</small></span></div></div></section>
    <section className="panel full-panel"><div className="panel-heading"><div><h2>{staff ? "Recent platform payments" : "Recent payments"}</h2><p>{staff ? "Latest payments across PayLink" : "Your latest payment activity"}</p></div><button className="text-button" onClick={() => navigate("payments")}>{staff ? "Payment activity" : "All payments"} <Icon name="chevron" size={15} /></button></div>{dashboardError && <p className="field-hint">{dashboardError}</p>}{payments.length ? <div className="activity-list">{payments.slice(0, 5).map((payment) => <div className="activity-row" key={payment.id}><span className="quick-icon purple-icon"><Icon name="receipt" size={17} /></span><span className="activity-copy"><strong><CompactId value={payment.reference} /></strong><small>{payment.history.length ? formatDate(payment.history[payment.history.length - 1].occurredAt) : "Payment record"}</small></span><span className={`status-chip ${payment.state === "Completed" ? "positive" : payment.state === "Unknown" ? "pending" : "negative"}`}>{payment.state}</span><strong>{money.format(payment.totalAmount)}</strong></div>)}</div> : <EmptyState icon="receipt" title={walletLoading ? "Loading payments" : "No recent payments"} description={dashboardError || (staff ? "Recent platform payments will appear here." : "Your payment records will appear here automatically.")} />}</section>
  </>;
}
