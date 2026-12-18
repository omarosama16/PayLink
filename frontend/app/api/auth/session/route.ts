import { NextResponse } from "next/server";
import { cookies } from "next/headers";
import { decryptSession, encryptSession } from "../sessionCrypto";

const sessionCookie = "paylink_session";

export async function POST(request: Request) {
  try {
    const { username, password } = await request.json() as { username?: string; password?: string };
    if (!username?.trim() || !password) {
      return NextResponse.json({ message: "Enter a username and password." }, { status: 400 });
    }

    const credentials = Buffer.from(`${username.trim()}:${password}`).toString("base64");
    const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";
    const response = await fetch(`${backendUrl}/api/customers/me`, {
      headers: { Authorization: `Basic ${credentials}` },
      cache: "no-store",
    });
    if (!response.ok) {
      return NextResponse.json({ message: response.status === 401 ? "Invalid username or password." : "Could not sign in." }, { status: response.status });
    }

    const user = await response.json() as { username: string; name?: string; phone?: string; customerId?: string; terminalId?: string; role: string; roles: string[] };
    const session = { authorization: `Basic ${credentials}`, user };
    const cookieStore = await cookies();
    cookieStore.set(sessionCookie, encryptSession(session), {
      httpOnly: true,
      sameSite: "lax",
      secure: process.env.NODE_ENV === "production",
      path: "/",
      maxAge: 60 * 60 * 8,
    });
    return NextResponse.json({ user });
  } catch {
    return NextResponse.json({ message: "Could not complete sign in." }, { status: 400 });
  }
}

export async function GET() {
  const cookieStore = await cookies();
  const value = cookieStore.get(sessionCookie)?.value;
  if (!value) return NextResponse.json({ user: null });
  let session: { authorization: string; user?: { username: string; name: string; role: string; roles: string[]; customerId?: string; phone?: string; terminalId?: string } };
  try {
    session = decryptSession<{ authorization: string }>(value);
  } catch {
    cookieStore.delete(sessionCookie);
    return NextResponse.json({ user: null });
  }

  try {
    const backendUrl = process.env.BACKEND_URL ?? "http://localhost:8080";
    const response = await fetch(`${backendUrl}/api/customers/me`, { headers: { Authorization: session.authorization }, cache: "no-store" });
    if (response.status === 401 || response.status === 403) {
      cookieStore.delete(sessionCookie);
      return NextResponse.json({ user: null });
    }
    if (!response.ok) return NextResponse.json({ user: session.user ?? null });
    const user = await response.json() as typeof session.user;
    if (user) {
      cookieStore.set(sessionCookie, encryptSession({ ...session, user }), {
        httpOnly: true,
        sameSite: "lax",
        secure: process.env.NODE_ENV === "production",
        path: "/",
        maxAge: 60 * 60 * 8,
      });
    }
    return NextResponse.json({ user: user ?? session.user ?? null });
  } catch {
    return NextResponse.json({ user: session.user ?? null });
  }
}

export async function DELETE() {
  const cookieStore = await cookies();
  cookieStore.delete(sessionCookie);
  return NextResponse.json({ user: null });
}
