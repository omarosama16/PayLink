export async function apiRequest<T>(
  path: string,
  _authorization: string,
  options: RequestInit = {},
): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");

  const response = await fetch(`/api/backend${path}`, { ...options, headers, cache: "no-store" });
  const contentType = response.headers.get("content-type") ?? "";
  const text = await response.text();
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const error = JSON.parse(text) as { message?: string; error?: string; code?: string };
      message = error.message ?? error.error ?? error.code ?? message;
    } catch { /* Keep the HTTP status when the server returned plain text. */ }
    throw new Error(message);
  }
  if (!text) return undefined as T;
  if (contentType.includes("application/json")) return JSON.parse(text) as T;
  return text as T;
}

export function jsonBody(value: unknown) {
  return JSON.stringify(value);
}
