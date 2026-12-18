import { createCipheriv, createDecipheriv, createHash, randomBytes } from "node:crypto";

const sessionSecret = process.env.PAYLINK_SESSION_SECRET ?? "local-paylink-session-secret-change-me";
const key = createHash("sha256").update(sessionSecret).digest();

export function encryptSession(value: unknown) {
  const iv = randomBytes(12);
  const cipher = createCipheriv("aes-256-gcm", key, iv);
  const encrypted = Buffer.concat([cipher.update(JSON.stringify(value), "utf8"), cipher.final()]);
  return Buffer.concat([iv, cipher.getAuthTag(), encrypted]).toString("base64url");
}

export function decryptSession<T>(value: string): T {
  const payload = Buffer.from(value, "base64url");
  if (payload.length < 29) throw new Error("Invalid session cookie");
  const iv = payload.subarray(0, 12);
  const tag = payload.subarray(12, 28);
  const encrypted = payload.subarray(28);
  const decipher = createDecipheriv("aes-256-gcm", key, iv);
  decipher.setAuthTag(tag);
  return JSON.parse(Buffer.concat([decipher.update(encrypted), decipher.final()]).toString("utf8")) as T;
}
