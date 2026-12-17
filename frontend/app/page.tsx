"use client";

import { useState, type FormEvent } from "react";
import { Icon } from "./components/Icon";
import { OverviewPage } from "./components/OverviewPage";
import { PaymentsPage } from "./components/PaymentsPage";
import { WalletPage } from "./components/WalletPage";
import type { Section, Wallet } from "./types";

const sections: { id: Section; label: string; icon: string }[] = [
  { id: "overview", label: "Overview", icon: "grid" },
  { id: "wallet", label: "Wallet", icon: "wallet" },
  { id: "payments", label: "Payments", icon: "receipt" },
];
const titles: Record<Section, string> = { overview: "Overview", wallet: "Wallet", payments: "Payments" };

export default function Home() {
  const [section, setSection] = useState<Section>("overview");
  const [customerId, setCustomerId] = useState("");
  const [wallet, setWallet] = useState<Wallet | null>(null);
  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [authorization, setAuthorization] = useState("");

  function signIn(event: FormEvent) {
    event.preventDefault();
    const bytes = new TextEncoder().encode(`${username}:${password}`);
    const binary = Array.from(bytes, (byte) => String.fromCharCode(byte)).join("");
    setAuthorization(`Basic ${btoa(binary)}`);
  }

  return <div className="app-shell" dir="ltr">
    <aside className="sidebar">
      <a className="brand" href="#home" onClick={() => setSection("overview")} aria-label="PayLink home"><span className="brand-mark"><span>p</span><i /></span><span className="brand-name">Pay<span>Link</span></span></a>
      <div className="workspace-switcher"><span className="workspace-avatar">M</span><span className="workspace-copy"><strong>Workspace</strong><small>Test account</small></span><Icon name="chevron" size={16} /></div>
      <div className="nav-caption">MAIN MENU</div>
      <nav className="side-nav" aria-label="Main navigation">{sections.map((item) => <button key={item.id} className={`nav-item ${section === item.id ? "is-active" : ""}`} onClick={() => setSection(item.id)}><Icon name={item.icon} size={19} /><span>{item.label}</span>{item.id === "payments" && <span className="nav-dot" />}</button>)}</nav>
      <div className="sidebar-spacer" />
      <div className="sidebar-help"><div className="help-orb"><Icon name="bolt" size={18} /></div><strong>Need a hand?</strong><p>Use the Postman collection to explore available requests and example payloads.</p><a href="https://www.postman.com/" target="_blank" rel="noreferrer">Open Postman <Icon name="arrow" size={14} /></a></div>
      <div className="sidebar-footer"><span className="online-dot" /> Demo workspace <span className="version">v1.0</span></div>
    </aside>
    <main className="main-area" id="home">
      <header className="topbar"><div className="topbar-title"><span className="mobile-brand">Pay<span>Link</span></span><span className="breadcrumb">Dashboard <Icon name="chevron" size={14} /> <strong>{titles[section]}</strong></span></div><div className="topbar-actions"><form className="credentials-form" onSubmit={signIn}><input aria-label="Account phone or staff username" placeholder="Phone or staff username" value={username} onChange={(event) => setUsername(event.target.value)} /><input aria-label="Password" type="password" placeholder="Password" value={password} onChange={(event) => setPassword(event.target.value)} /><button className="primary-button" type="submit">Sign in</button>{authorization && <button className="icon-button" type="button" onClick={() => setAuthorization("")} aria-label="Sign out">×</button>}</form><span className="user-avatar">{authorization ? username.slice(0, 1).toUpperCase() : "?"}</span></div></header>
      <div className="content-wrap">
        {section === "overview" && <OverviewPage wallet={wallet} navigate={setSection} />}
        {section === "wallet" && <WalletPage wallet={wallet} customerId={customerId} setCustomerId={setCustomerId} setWallet={setWallet} authorization={authorization} />}
        {section === "payments" && <PaymentsPage authorization={authorization} />}
        <footer className="main-footer"><span>© 2026 PayLink</span><span><i className="online-dot" /> API connected</span><span>Payments workspace</span></footer>
      </div>
    </main>
  </div>;
}
