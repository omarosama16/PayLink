"use client";

import { useState, type MouseEvent } from "react";

export function compactIdentifier(value: string) {
  if (!value || value.length <= 18) return value;
  const prefixMatch = value.match(/^(PL-|TOPUP-)/i);
  const prefix = prefixMatch?.[0] ?? "";
  const raw = prefix ? value.slice(prefix.length) : value;
  return `${prefix}${raw.slice(0, 8)}...${raw.slice(-4)}`;
}

export function CompactId({ value, className = "" }: { value: string; className?: string }) {
  const [copied, setCopied] = useState(false);

  async function copy(event: MouseEvent<HTMLButtonElement>) {
    event.stopPropagation();
    try {
      await navigator.clipboard.writeText(value);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1400);
    } catch {
      setCopied(false);
    }
  }

  return <span className={`compact-id ${className}`} dir="ltr" title={value}>
    <span className="compact-id-text">{compactIdentifier(value)}</span>
    <button className="compact-id-copy" type="button" onClick={(event) => void copy(event)} aria-label={`Copy ${value}`} title={copied ? "Copied" : "Copy full value"}>{copied ? "Copied" : "Copy"}</button>
  </span>;
}
