import type { Metadata, Viewport } from "next";
import { Inter, Space_Grotesk } from "next/font/google";
import Navbar from "@/components/Navbar";
import SmoothScroll from "@/components/SmoothScroll";
import "./globals.css";

const display = Space_Grotesk({
  subsets: ["latin"],
  variable: "--font-display-face",
  display: "swap",
});

const body = Inter({
  subsets: ["latin"],
  variable: "--font-body-face",
  display: "swap",
});

const description =
  "A fluid Android launcher with a live .nori theme marketplace.";
const siteUrl =
  process.env.CF_PAGES_URL || process.env.NEXT_PUBLIC_SITE_URL || "http://localhost:3000";

export const metadata: Metadata = {
  metadataBase: new URL(siteUrl),
  title: {
    default: "Nori Launcher",
    template: "%s | Nori Launcher",
  },
  description,
  applicationName: "Nori Launcher",
  openGraph: {
    type: "website",
    url: "/",
    siteName: "Nori Launcher",
    title: "Nori Launcher",
    description,
    images: [
      {
        url: "/icon.svg",
        width: 240,
        height: 240,
        alt: "Nori Launcher icon",
      },
    ],
  },
  twitter: {
    card: "summary_large_image",
    title: "Nori Launcher",
    description,
    images: ["/icon.svg"],
  },
  icons: {
    icon: "/icon.svg",
    shortcut: "/icon.svg",
    apple: "/icon.svg",
    other: { rel: "mask-icon", url: "/icon.svg" },
  },
};

export const viewport: Viewport = {
  themeColor: "oklch(0.13 0.008 220)",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return (
    <html lang="en" className={`${display.variable} ${body.variable}`}>
      <body>
        <SmoothScroll />
        <Navbar />
        {children}
      </body>
    </html>
  );
}
