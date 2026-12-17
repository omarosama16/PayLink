import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "PayLink | Dashboard",
  description: "Manage wallets and track payments with PayLink",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" dir="ltr">
      <body>{children}</body>
    </html>
  );
}
