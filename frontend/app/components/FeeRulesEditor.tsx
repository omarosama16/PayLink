"use client";

import { useState } from "react";

export type FeeRule = {
  strategyType: string;
  billerCode: string | null;
  serviceCategory: string | null;
  parameters: Record<string, number>;
  enabled: boolean;
};

export function FeeRulesEditor({ rules, onChange }: { rules: FeeRule[]; onChange: (rules: FeeRule[]) => void }) {
  const [draft, setDraft] = useState({ strategyType: "FIXED", billerCode: "", serviceCategory: "", amount: "2.5", rate: "0.015", minimum: "1", threshold: "200", lowFee: "2", highFee: "4" });
  function addRule() {
    const parameters: Record<string, number> = draft.strategyType === "FIXED"
      ? { amount: Number(draft.amount) }
      : draft.strategyType === "PERCENTAGE"
        ? { rate: Number(draft.rate), minimum: Number(draft.minimum) }
        : draft.strategyType === "TIERED"
          ? { threshold: Number(draft.threshold), lowFee: Number(draft.lowFee), highFee: Number(draft.highFee) }
          : {};
    onChange([...rules, { strategyType: draft.strategyType, billerCode: draft.billerCode || null, serviceCategory: draft.serviceCategory || null, parameters, enabled: true }]);
  }

  return <div className="fee-rules-editor">
    <div className="panel-heading"><div><h3>Custom fee rules</h3><p>Rules are matched by biller and service category</p></div></div>
    {rules.map((rule, index) => <div className="fee-rule-row" key={`${rule.strategyType}-${index}`}><span className={`status-chip ${rule.enabled ? "positive" : "negative"}`}>{rule.enabled ? "Enabled" : "Paused"}</span><div><strong>{rule.strategyType}</strong><small>{rule.billerCode || "Any biller"} · {rule.serviceCategory || "Any category"}</small><small>{Object.entries(rule.parameters).map(([name, value]) => `${name}: ${value}`).join(" · ") || "No parameters"}</small></div><button type="button" className="text-button" onClick={() => onChange(rules.map((item, itemIndex) => itemIndex === index ? { ...item, enabled: !item.enabled } : item))}>{rule.enabled ? "Pause" : "Enable"}</button><button type="button" className="text-button danger-text" onClick={() => onChange(rules.filter((_, itemIndex) => itemIndex !== index))}>Remove</button></div>)}
    <div className="fee-rule-builder"><strong>Add a rule</strong><div className="form-two-columns"><div><label>Fee strategy</label><select value={draft.strategyType} onChange={(e) => setDraft({ ...draft, strategyType: e.target.value })}><option value="FIXED">Fixed amount</option><option value="PERCENTAGE">Percentage</option><option value="TIERED">Tiered fee</option><option value="PROMOTION">Free promotion</option></select></div><div><label>Provider code <span className="label-unit">Optional</span></label><input value={draft.billerCode} onChange={(e) => setDraft({ ...draft, billerCode: e.target.value.toUpperCase() })} placeholder="Any provider" /></div><div><label>Service category <span className="label-unit">Optional</span></label><select value={draft.serviceCategory} onChange={(e) => setDraft({ ...draft, serviceCategory: e.target.value })}><option value="">All categories</option><option>WATER</option><option>ELECTRICITY</option><option>MOBILE</option><option>INTERNET</option></select></div>
      {draft.strategyType === "FIXED" && <div><label>Fee amount (EGP)</label><input type="number" min="0" step="0.01" value={draft.amount} onChange={(e) => setDraft({ ...draft, amount: e.target.value })} /></div>}
      {draft.strategyType === "PERCENTAGE" && <><div><label>Rate</label><input type="number" min="0" max="1" step="0.001" value={draft.rate} onChange={(e) => setDraft({ ...draft, rate: e.target.value })} /></div><div><label>Minimum fee (EGP)</label><input type="number" min="0" step="0.01" value={draft.minimum} onChange={(e) => setDraft({ ...draft, minimum: e.target.value })} /></div></>}
      {draft.strategyType === "TIERED" && <><div><label>Amount threshold (EGP)</label><input type="number" min="0" step="0.01" value={draft.threshold} onChange={(e) => setDraft({ ...draft, threshold: e.target.value })} /></div><div><label>Fee below threshold (EGP)</label><input type="number" min="0" step="0.01" value={draft.lowFee} onChange={(e) => setDraft({ ...draft, lowFee: e.target.value })} /></div><div><label>Fee above threshold (EGP)</label><input type="number" min="0" step="0.01" value={draft.highFee} onChange={(e) => setDraft({ ...draft, highFee: e.target.value })} /></div></>}
      </div><button type="button" className="secondary-button" onClick={addRule}>Add fee rule</button></div>
  </div>;
}
