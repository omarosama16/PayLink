import { NextResponse } from "next/server";
import { cookies } from "next/headers";
import { decryptSession } from "../../auth/sessionCrypto";

type Session = { authorization?: string };
type RouteContext = { params: Promise<{ path: string[] }> };

async function proxy(request: Request, context: RouteContext) {
  const { path } = await context.params;
  const target = new URL(`${process.env.BACKEND_URL ?? "http://localhost:8080"}/${path.map(encodeURIComponent).join("/")}`);
  target.search = new URL(request.url).search;

  const headers = new Headers(request.headers);
  headers.delete("host");
  headers.delete("cookie");
  const cookieStore = await cookies();
  const cookieValue = cookieStore.get("paylink_session")?.value;
  if (cookieValue) {
    try {
      const session = decryptSession<Session>(cookieValue);
      if (session.authorization) headers.set("Authorization", session.authorization);
    } catch { /* Treat an invalid cookie as an anonymous request. */ }
  }

  const method = request.method;
  const body = method === "GET" || method === "HEAD" ? undefined : await request.arrayBuffer();
  try {
    const upstream = await fetch(target, { method, headers, body, cache: "no-store", redirect: "manual" });
    const responseHeaders = new Headers(upstream.headers);
    responseHeaders.delete("content-encoding");
    responseHeaders.delete("content-length");
    // The frontend owns sign-in through its HttpOnly session cookie. Forwarding
    // the backend's Basic challenge makes browsers open a second native login UI.
    responseHeaders.delete("www-authenticate");
    return new NextResponse(upstream.body, { status: upstream.status, headers: responseHeaders });
  } catch {
    return NextResponse.json({ message: "Backend service is unavailable." }, { status: 502 });
  }
}

export const GET = proxy;
export const POST = proxy;
export const PUT = proxy;
export const PATCH = proxy;
export const DELETE = proxy;
