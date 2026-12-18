"use client";

import { useEffect, useState, type FormEvent } from "react";
import { Icon } from "./components/Icon";
import { OverviewPage } from "./components/OverviewPage";
import { PaymentsPage } from "./components/PaymentsPage";
import { WalletPage } from "./components/WalletPage";
import { CustomerManagementPage } from "./components/CustomerManagementPage";
import { AgentManagementPage } from "./components/AgentManagementPage";
import { CatalogPage } from "./components/CatalogPage";
import { BillInquiryPage } from "./components/BillInquiryPage";
import { RefundsPage } from "./components/RefundsPage";
import { OperationsPage } from "./components/OperationsPage";
import { ApiExplorerPage } from "./components/ApiExplorerPage";
import { AdminDashboardPage } from "./components/AdminDashboardPage";
import { SupportDashboardPage } from "./components/SupportDashboardPage";
import { AdminInvoicesPage } from "./components/AdminInvoicesPage";
import { DemoTestsPage } from "./components/DemoTestsPage";
import { apiRequest } from "./api/http";
import type { Payment, Section, Wallet } from "./types";

type User = { username: string; name: string; role: string; roles: string[]; customerId?: string; phone?: string; terminalId?: string };

const sections: { id: Section; label: string; icon: string }[] = [
  { id: "overview", label: "Overview", icon: "grid" },
  { id: "customers", label: "Customers", icon: "search" },
  { id: "agents", label: "Agents", icon: "wallet" },
  { id: "catalog", label: "Services", icon: "grid" },
  { id: "inquiry", label: "Bill inquiry", icon: "receipt" },
  { id: "invoices", label: "Bill history", icon: "receipt" },
  { id: "wallet", label: "Wallet", icon: "wallet" },
  { id: "payments", label: "Payments", icon: "receipt" },
  { id: "refunds", label: "Refunds", icon: "arrow" },
  { id: "operations", label: "Operations", icon: "bolt" },
  { id: "demo", label: "Demo tests", icon: "bolt" },
  { id: "api", label: "API Explorer", icon: "grid" },
];

const titles: Record<Section, string> = {
  overview: "Overview", customers: "Customers", agents: "Agents", catalog: "Services",
  inquiry: "Bill inquiry", invoices: "Bill history", wallet: "Wallet", payments: "Payments", refunds: "Refunds",
  operations: "Operations", demo: "Demo tests", api: "API Explorer",
};

export default function Home() {
  const [section, setSection] = useState<Section>("overview");
  const [customerId, setCustomerId] = useState("");
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [walletLoading, setWalletLoading] = useState(true);
  const [walletLoadError, setWalletLoadError] = useState("");
  const [recentPayments, setRecentPayments] = useState<Payment[]>([]);
  const [dashboardError, setDashboardError] = useState("");
  const [dataVersion, setDataVersion] = useState(0);
  const [billInquirySelection, setBillInquirySelection] = useState<{ billerCode: string; serviceId: string } | null>(null);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [currentUser, setCurrentUser] = useState<User | null>(null);
  const [sessionLoading, setSessionLoading] = useState(true);
  const [signingIn, setSigningIn] = useState(false);
  const [signInMessage, setSignInMessage] = useState("");
  const [signInError, setSignInError] = useState(false);
  const [apiStatus, setApiStatus] = useState<"checking" | "connected" | "offline">("checking");
  const authorization = currentUser ? "cookie-session" : "";

  useEffect(() => {
    let active = true;
    if (sessionLoading) return () => { active = false; };
    if (!authorization) return () => { active = false; };

    const profileCustomerId = currentUser?.customerId;
    const selectedWalletId = profileCustomerId ?? ((currentUser?.role === "ADMIN" || currentUser?.role === "SUPPORT") ? customerId : "");

    const walletRequest = selectedWalletId
      ? apiRequest<Wallet>(`/api/wallets/${encodeURIComponent(selectedWalletId)}`, authorization)
          .then((data) => { if (active) { setWallet(data); setWalletLoadError(""); } })
          .catch((cause: unknown) => {
            if (!active) return;
            setWallet(null);
            setWalletLoadError(cause instanceof Error ? cause.message : "Could not load the wallet.");
          })
      : Promise.resolve().then(() => { if (active) setWallet(null); });

    const paymentRequest = apiRequest<Payment[]>("/api/payments/my", authorization)
      .then((data) => { if (active) { setRecentPayments(data); setDashboardError(""); } })
      .catch((cause: unknown) => {
        if (!active) return;
        setDashboardError(cause instanceof Error ? cause.message : "Could not load recent payments.");
        setRecentPayments([]);
      });

    void Promise.all([walletRequest, paymentRequest]).finally(() => { if (active) setWalletLoading(false); });
    return () => { active = false; };
  }, [authorization, currentUser?.customerId, currentUser?.role, customerId, dataVersion, sessionLoading]);

  function updateCustomerId(id: string) {
    setCustomerId(id);
    const validUuid = /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(id.trim());
    if (!validUuid) {
      setWallet(null);
      setWalletLoading(false);
      setWalletLoadError("");
    }
  }

  useEffect(() => {
    let active = true;
    fetch("/api/backend/actuator/health", { cache: "no-store" })
      .then((response) => response.ok ? response.json() as Promise<{ status?: string }> : Promise.reject())
      .then((health) => { if (active) setApiStatus(health.status === "UP" ? "connected" : "offline"); })
      .catch(() => { if (active) setApiStatus("offline"); });

    fetch("/api/auth/session", { cache: "no-store" })
      .then((response) => response.json() as Promise<{ user: User | null }>)
      .then(({ user }) => {
        if (!active) return;
        setCurrentUser(user);
        if (user?.username) setUsername(user.username);
        if (user?.customerId) setCustomerId(user.customerId);
      })
      .catch(() => { if (active) setCurrentUser(null); })
      .finally(() => { if (active) { setSessionLoading(false); setWalletLoading(false); } });

    return () => { active = false; };
  }, []);

  async function signIn(event: FormEvent) {
    event.preventDefault();
    if (!username.trim() || !password) {
      setSignInMessage("Enter a username and password.");
      setSignInError(true);
      return;
    }

    setSigningIn(true);
    setWalletLoading(true);
    setWalletLoadError("");
    setDashboardError("");
    setSignInMessage("Signing in…");
    setSignInError(false);
    try {
      const response = await fetch("/api/auth/session", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ username: username.trim(), password }),
        cache: "no-store",
      });
      const result = await response.json() as { user?: User; message?: string };
      if (!response.ok || !result.user) throw new Error(result.message ?? `Sign-in failed (${response.status}).`);
      setCurrentUser(result.user);
      setUsername(result.user.username);
      if (result.user.customerId) setCustomerId(result.user.customerId);
      setPassword("");
      setSignInMessage("");
      setSignInError(false);
    } catch (cause) {
      setCurrentUser(null);
      setWalletLoading(false);
      setSignInMessage(cause instanceof Error ? cause.message : "Sign-in failed.");
      setSignInError(true);
    } finally {
      setSigningIn(false);
    }
  }

  async function signOut() {
    setCurrentUser(null);
    setSection("overview");
    setUsername("");
    setPassword("");
    setWallet(null);
    setRecentPayments([]);
    setCustomerId("");
    setWalletLoading(false);
    setWalletLoadError("");
    setDashboardError("");
    setSignInMessage("");
    setSignInError(false);
    try {
      const response = await fetch("/api/auth/session", { method: "DELETE" });
      if (!response.ok) throw new Error("The server could not clear the session cookie.");
    } catch {
      setSignInMessage("Signed out here, but the server session could not be cleared. Check your connection and try again.");
      setSignInError(true);
    }
  }

  function refreshAccountData() {
    setWalletLoading(true);
    setDataVersion((version) => version + 1);
  }

  const role = currentUser?.role ?? "";
  const isStaff = role === "ADMIN" || role === "SUPPORT";
  const visibleSections = sections.filter((item) => {
    if (!currentUser) return item.id === "overview" || item.id === "catalog";
    if (item.id === "agents" || item.id === "operations" || item.id === "api" || item.id === "invoices") return role === "ADMIN";
    if (item.id === "demo") return role !== "AGENT";
    if (item.id === "customers") return isStaff;
    if (item.id === "refunds") return role !== "AGENT";
    return true;
  });

  return <div className="app-shell" dir="ltr">
    <aside className="sidebar">
      <a className="brand" href="#home" onClick={() => setSection("overview")} aria-label="PayLink home"><span className="brand-mark"><span>p</span><i /></span><span className="brand-name">Pay<span>Link</span></span></a>
      <div className="workspace-switcher"><span className="workspace-avatar">{currentUser?.name.slice(0, 1).toUpperCase() ?? "P"}</span><span className="workspace-copy"><strong>{currentUser?.name ?? "PayLink"}</strong><small>{currentUser?.role ?? "Guest workspace"}</small></span><Icon name="chevron" size={16} /></div>
      <div className="nav-caption">MAIN MENU</div>
      <nav className="side-nav" aria-label="Main navigation">{visibleSections.map((item) => <button key={item.id} className={`nav-item ${section === item.id ? "is-active" : ""}`} onClick={() => setSection(item.id)}><Icon name={item.icon} size={19} /><span>{item.label}</span>{item.id === "payments" && <span className="nav-dot" />}</button>)}</nav>
      <div className="sidebar-spacer" />
      <div className="sidebar-help"><div className="help-orb"><Icon name="bolt" size={18} /></div><strong>PayLink workspace</strong><p>Manage customer accounts, bill payments, and provider operations.</p></div>
      <div className="sidebar-footer"><span className={`online-dot api-${apiStatus}`} /> {apiStatus === "connected" ? "API connected" : apiStatus === "offline" ? "API unavailable" : "Connecting…"}<span className="version">v1.0</span></div>
    </aside>
    <main className="main-area" id="home">
      <header className="topbar">
        <div className="topbar-title"><span className="mobile-brand">Pay<span>Link</span></span><span className="breadcrumb">Dashboard <Icon name="chevron" size={14} /> <strong>{titles[section]}</strong></span></div>
        <div className="topbar-actions">
          {currentUser ? <div className="account-menu"><span className="user-avatar">{currentUser.name.slice(0, 1).toUpperCase()}</span><span className="account-copy"><strong>{currentUser.name}</strong><small>{currentUser.phone ?? currentUser.role}</small></span><button className="secondary-button" type="button" onClick={() => void signOut()}>Sign out</button></div> : <form className="credentials-form" onSubmit={signIn}>
            <input aria-label="Account phone or staff username" placeholder="Phone or staff username" value={username} onChange={(event) => setUsername(event.target.value)} disabled={signingIn || sessionLoading} />
            <input aria-label="Password" type="password" placeholder="Password" value={password} onChange={(event) => setPassword(event.target.value)} disabled={signingIn || sessionLoading} />
            <button className="primary-button" type="submit" disabled={signingIn || sessionLoading}>{signingIn ? "Signing in…" : sessionLoading ? "Loading…" : "Sign in"}</button>
          </form>}
          {signInMessage && <span className={`sign-in-status ${signInError ? "error" : ""}`}>{signInMessage}</span>}
          {!currentUser && <span className="user-avatar">?</span>}
        </div>
      </header>
      <div className="content-wrap">
        {section === "overview" && (role === "ADMIN" ? <AdminDashboardPage authorization={authorization} navigate={setSection} /> : role === "SUPPORT" ? <SupportDashboardPage authorization={authorization} navigate={setSection} /> : <OverviewPage wallet={wallet} payments={recentPayments} userName={currentUser?.name} role={role} walletLoading={walletLoading} walletLoadError={walletLoadError} dashboardError={dashboardError} navigate={setSection} />)}
        {section === "customers" && <CustomerManagementPage authorization={authorization} />}
        {section === "agents" && <AgentManagementPage authorization={authorization} />}
        {section === "catalog" && <CatalogPage authorization={authorization} role={role} onChooseService={(billerCode, serviceId) => { setBillInquirySelection({ billerCode, serviceId }); setSection("inquiry"); }} />}
        {section === "inquiry" && <BillInquiryPage authorization={authorization} customerId={customerId} role={role} terminalId={currentUser?.terminalId ?? ""} initialSelection={billInquirySelection} onDataChanged={refreshAccountData} />}
        {section === "invoices" && <AdminInvoicesPage authorization={authorization} />}
        {section === "wallet" && <WalletPage wallet={wallet} walletLoading={walletLoading} walletLoadError={walletLoadError} customerId={customerId} setCustomerId={updateCustomerId} setWallet={setWallet} authorization={authorization} role={role} />}
        {section === "payments" && <PaymentsPage authorization={authorization} customerId={customerId} role={role} terminalId={currentUser?.terminalId ?? ""} onDataChanged={refreshAccountData} onStartBillPayment={() => setSection("inquiry")} />}
        {section === "refunds" && <RefundsPage authorization={authorization} customerId={customerId} role={role} onDataChanged={refreshAccountData} />}
        {section === "operations" && <OperationsPage authorization={authorization} />}
        {section === "demo" && <DemoTestsPage customerId={customerId} role={role} />}
        {section === "api" && <ApiExplorerPage authorization={authorization} />}
        <footer className="main-footer"><span>© 2026 PayLink</span><span><i className={`online-dot api-${apiStatus}`} /> {apiStatus === "connected" ? "API connected" : apiStatus === "offline" ? "API unavailable" : "Connecting to API"}</span><span>Payments workspace</span></footer>
      </div>
    </main>
  </div>;
}
