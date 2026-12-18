export type LedgerEntry = { id: string; type: string; amount: number; reference: string; createdAt: string };
export type Wallet = { id: string; currency: string; availableBalance: number; heldBalance: number; entries: LedgerEntry[] };
export type PaymentTransition = { id: string; fromState: string | null; toState: string; event: string; occurredAt: string };
export type Payment = { id: string; reference: string; state: string; amount: number; fee: number; totalAmount: number; history: PaymentTransition[]; outcomeReason: string | null };
export type Section = "overview" | "customers" | "agents" | "catalog" | "inquiry" | "invoices" | "wallet" | "payments" | "refunds" | "operations" | "demo" | "api";

export const money = new Intl.NumberFormat("en-US", { style: "currency", currency: "EGP", maximumFractionDigits: 2 });
export const formatDate = (value: string) => new Intl.DateTimeFormat("en-US", { dateStyle: "medium", timeStyle: "short" }).format(new Date(value));

