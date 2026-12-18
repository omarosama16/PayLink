"use client";

import { useCallback, useEffect, useState, type FormEvent } from "react";
import { apiRequest, jsonBody } from "../api/http";
import { Feedback } from "./Feedback";
import { money } from "../types";

type Biller = { id: string; code: string; name: string; protocol: string; active: boolean };
type Service = { id: string; name: string; category: string; requiredFields: string[]; minAmount: number; maxAmount: number; active: boolean };

export function CatalogPage({ authorization, role, onChooseService }: { authorization: string; role: string; onChooseService: (billerCode: string, serviceId: string) => void }) {
  const canManageCatalog = role === "ADMIN";
  const [billers, setBillers] = useState<Biller[]>([]);
  const [selectedBiller, setSelectedBiller] = useState<Biller | null>(null);
  const [editingBiller, setEditingBiller] = useState<Biller | null>(null);
  const [editingService, setEditingService] = useState<Service | null>(null);
  const [services, setServices] = useState<Service[]>([]);
  const [message, setMessage] = useState("");
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);
  const [billerForm, setBillerForm] = useState({ code: "", name: "", protocol: "MOCK", reason: "New catalog entry" });
  const [serviceForm, setServiceForm] = useState({ name: "", category: "WATER", requiredFields: "accountNumber", minAmount: "5", maxAmount: "10000", reason: "New catalog entry" });
  const visibleBillers = canManageCatalog ? billers : billers.filter((biller) => biller.active);
  const visibleServices = canManageCatalog ? services : services.filter((service) => service.active);

  const loadBillers = useCallback(async () => {
    try { setBillers(await apiRequest<Biller[]>("/api/billers", authorization)); }
    catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not load the service catalog."); setError(true); }
  }, [authorization]);
  useEffect(() => {
    let active = true;
    void apiRequest<Biller[]>("/api/billers", authorization)
      .then((items) => { if (active) setBillers(items); })
      .catch((cause) => { if (active) { setMessage(cause instanceof Error ? cause.message : "Could not load the service catalog."); setError(true); } });
    return () => { active = false; };
  }, [authorization]); // Load the public catalog on entry.

  async function showServices(biller: Biller) {
    setSelectedBiller(biller); setMessage("");
    setEditingService(null);
    try { setServices(await apiRequest<Service[]>(`/api/billers/${encodeURIComponent(biller.code)}/services`, authorization)); }
    catch (cause) { setServices([]); setMessage(cause instanceof Error ? cause.message : "Could not load services."); setError(true); }
  }

  async function createBiller(event: FormEvent) {
    event.preventDefault(); setBusy(true); setMessage("");
    try {
      const path = editingBiller ? `/api/billers/${editingBiller.id}` : "/api/billers";
      await apiRequest<Biller>(path, authorization, { method: editingBiller ? "PUT" : "POST", body: jsonBody({ ...billerForm, id: editingBiller?.id ?? null, active: true }) });
      setMessage(editingBiller ? "Biller details updated." : "Biller added to the catalog."); setError(false); setEditingBiller(null); setBillerForm({ code: "", name: "", protocol: "MOCK", reason: "New catalog entry" }); await loadBillers();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not add the biller."); setError(true); }
    finally { setBusy(false); }
  }

  async function createService(event: FormEvent) {
    event.preventDefault(); if (!selectedBiller) return;
    setBusy(true); setMessage("");
    try {
      const requiredFields = serviceForm.requiredFields.split(",").map((field) => field.trim()).filter(Boolean);
      const path = `/api/billers/${selectedBiller.id}/services${editingService ? `/${editingService.id}` : ""}`;
      await apiRequest<Service>(path, authorization, { method: editingService ? "PUT" : "POST", body: jsonBody({ ...serviceForm, id: editingService?.id ?? null, requiredFields, minAmount: Number(serviceForm.minAmount), maxAmount: Number(serviceForm.maxAmount), active: true }) });
      setMessage(editingService ? "Service details updated." : "Service added to the catalog."); setError(false); setEditingService(null); setServiceForm({ name: "", category: "WATER", requiredFields: "accountNumber", minAmount: "5", maxAmount: "10000", reason: "New catalog entry" }); await showServices(selectedBiller);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not add the service."); setError(true); }
    finally { setBusy(false); }
  }

  async function disableBiller(biller: Biller) {
    if (!window.confirm(`Disable ${biller.name}?`)) return;
    setBusy(true);
    try {
      await apiRequest<void>(`/api/billers/${biller.id}`, authorization, { method: "DELETE", body: jsonBody({ id: biller.id, code: biller.code, name: biller.name, protocol: biller.protocol, active: false, reason: "Disabled from service catalog" }) });
      setMessage(`${biller.name} disabled.`); setError(false); await loadBillers();
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not disable the biller."); setError(true); }
    finally { setBusy(false); }
  }

  function editBiller(biller: Biller) {
    setEditingBiller(biller);
    setBillerForm({ code: biller.code, name: biller.name, protocol: biller.protocol, reason: "Catalog details updated" });
    document.getElementById("catalog-biller-form")?.scrollIntoView({ behavior: "smooth", block: "center" });
  }

  function editService(service: Service) {
    setEditingService(service);
    setServiceForm({ name: service.name, category: service.category, requiredFields: service.requiredFields.join(", "), minAmount: String(service.minAmount), maxAmount: String(service.maxAmount), reason: "Catalog details updated" });
    document.getElementById("catalog-service-form")?.scrollIntoView({ behavior: "smooth", block: "center" });
  }

  async function disableService(service: Service) {
    if (!selectedBiller || !window.confirm(`Disable ${service.name}?`)) return;
    setBusy(true);
    try {
      await apiRequest<void>(`/api/billers/${selectedBiller.id}/services/${service.id}`, authorization, { method: "DELETE", body: jsonBody({ id: service.id, name: service.name, category: service.category, requiredFields: service.requiredFields, minAmount: service.minAmount, maxAmount: service.maxAmount, active: false, reason: "Disabled from service catalog" }) });
      setMessage(`${service.name} disabled.`); setError(false); await showServices(selectedBiller);
    } catch (cause) { setMessage(cause instanceof Error ? cause.message : "Could not disable the service."); setError(true); }
    finally { setBusy(false); }
  }

  return <>
    <section className="page-heading"><div><div className="eyebrow"><span className="eyebrow-line" /> SERVICE CATALOG</div><h1>{canManageCatalog ? <>Billers &amp; <span>services</span></> : <>PayLink <span>services</span></>}</h1><p>{canManageCatalog ? "Manage the biller directory, service availability, and payment limits." : "Browse available bill payment services and start a payment."}</p></div></section>
    <section className="catalog-layout"><div className="panel catalog-panel"><div className="panel-heading"><div><h2>{canManageCatalog ? "Biller directory" : "Available billers"}</h2><p>{visibleBillers.length} billers available</p></div>{canManageCatalog && <button className="text-button" onClick={() => void loadBillers()}>Refresh</button>}</div>
      {visibleBillers.length ? <div className="catalog-list">{visibleBillers.map((biller) => <article className={`catalog-item ${selectedBiller?.id === biller.id ? "selected" : ""}`} key={biller.id}><button className="catalog-select" onClick={() => void showServices(biller)}><span className="catalog-icon">{biller.name.slice(0, 1)}</span><span><strong>{biller.name}</strong><small>{canManageCatalog ? `${biller.code} · ${biller.protocol}` : "View available services"}</small></span></button>{canManageCatalog && <><span className={`status-chip ${biller.active ? "positive" : "negative"}`}>{biller.active ? "Active" : "Disabled"}</span>{biller.active && <><button className="text-button" disabled={busy} onClick={() => editBiller(biller)}>Edit</button><button className="text-button danger-text" disabled={busy} onClick={() => void disableBiller(biller)}>Disable</button></>}</>}</article>)}</div> : <p className="empty-hint">No services are available right now.</p>}
    </div><div className="panel catalog-panel"><div className="panel-heading"><div><h2>{selectedBiller ? `${selectedBiller.name} services` : "Choose a biller"}</h2><p>{selectedBiller ? "Service availability and amount limits" : "Select a biller to view its services"}</p></div></div>
      {selectedBiller && <>{visibleServices.map((service) => <article className="service-row" key={service.id}><div><strong>{service.name}</strong><small>{service.category} · {money.format(service.minAmount)}–{money.format(service.maxAmount)}</small>{canManageCatalog && <small>Required: {service.requiredFields.join(", ") || "None"}</small>}</div>{canManageCatalog ? <><span className={`status-chip ${service.active ? "positive" : "negative"}`}>{service.active ? "Active" : "Disabled"}</span>{service.active && <><button className="text-button" disabled={busy} onClick={() => editService(service)}>Edit</button><button className="text-button danger-text" disabled={busy} onClick={() => void disableService(service)}>Disable</button></>}</> : <button className="secondary-button" onClick={() => onChooseService(selectedBiller.code, service.id)}>Pay bill</button>}</article>)}{visibleServices.length === 0 && <p className="empty-hint">No active services are currently available from this biller.</p>}
        {canManageCatalog && <form id="catalog-service-form" className="form-stack catalog-create-form" onSubmit={createService}><h3>{editingService ? "Edit service" : "Add service"}</h3><label>Service name</label><input required value={serviceForm.name} onChange={(e) => setServiceForm({ ...serviceForm, name: e.target.value })} /><div className="form-two-columns"><div><label>Category</label><select value={serviceForm.category} onChange={(e) => setServiceForm({ ...serviceForm, category: e.target.value })}><option>WATER</option><option>ELECTRICITY</option><option>MOBILE</option><option>INTERNET</option></select></div><div><label>Required fields</label><input value={serviceForm.requiredFields} onChange={(e) => setServiceForm({ ...serviceForm, requiredFields: e.target.value })} /></div></div><div className="form-two-columns"><div><label>Minimum amount</label><input type="number" min="0" step="0.01" value={serviceForm.minAmount} onChange={(e) => setServiceForm({ ...serviceForm, minAmount: e.target.value })} /></div><div><label>Maximum amount</label><input type="number" min="0" step="0.01" value={serviceForm.maxAmount} onChange={(e) => setServiceForm({ ...serviceForm, maxAmount: e.target.value })} /></div></div><label>Reason</label><input required value={serviceForm.reason} onChange={(e) => setServiceForm({ ...serviceForm, reason: e.target.value })} /><div className="action-row"><button className="primary-button" disabled={busy}>{editingService ? "Save service" : "Add service"}</button>{editingService && <button type="button" className="secondary-button" onClick={() => { setEditingService(null); setServiceForm({ name: "", category: "WATER", requiredFields: "accountNumber", minAmount: "5", maxAmount: "10000", reason: "New catalog entry" }); }}>Cancel</button>}</div></form>}
      </>}
    </div></section>
    {canManageCatalog && <section className="panel catalog-add-biller"><div className="panel-heading"><div><h2>{editingBiller ? `Edit ${editingBiller.name}` : "Add a biller"}</h2><p>Manage the provider record in the service catalog</p></div></div><form id="catalog-biller-form" className="form-stack form-two-columns" onSubmit={createBiller}><div><label>Provider code</label><input required value={billerForm.code} onChange={(e) => setBillerForm({ ...billerForm, code: e.target.value.toUpperCase() })} /></div><div><label>Provider name</label><input required value={billerForm.name} onChange={(e) => setBillerForm({ ...billerForm, name: e.target.value })} /></div><div><label>Integration protocol</label><input required value={billerForm.protocol} onChange={(e) => setBillerForm({ ...billerForm, protocol: e.target.value })} /></div><div><label>Reason</label><input required value={billerForm.reason} onChange={(e) => setBillerForm({ ...billerForm, reason: e.target.value })} /><div className="form-submit"><button className="primary-button" disabled={busy}>{editingBiller ? "Save biller" : "Add biller"}</button>{editingBiller && <button type="button" className="secondary-button" onClick={() => { setEditingBiller(null); setBillerForm({ code: "", name: "", protocol: "MOCK", reason: "New catalog entry" }); }}>Cancel</button>}</div></div></form></section>}
    {message && <Feedback message={message} error={error} />}
  </>;
}
