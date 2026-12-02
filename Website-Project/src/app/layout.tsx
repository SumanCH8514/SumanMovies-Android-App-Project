import type { Metadata, Viewport } from "next";
import { Inter } from "next/font/google";
import type { ReactNode } from "react";
import { siteConfig } from "@/config/site";
import { withBasePath } from "@/lib/utils";
import { buildOrganizationJsonLd, buildWebsiteJsonLd } from "@/lib/metadata";
import { ThemeProvider } from "@/components/theme/ThemeProvider";
import { MotionProvider, PageTransition } from "@/components/motion/MotionPrimitives";
import { SiteHeader } from "@/components/layout/SiteHeader";
import { SiteFooter } from "@/components/layout/SiteFooter";
import { JsonLd } from "@/components/ui/JsonLd";
import "./globals.css";

const inter = Inter({
  subsets: ["latin"],
  display: "swap",
  variable: "--font-inter",
});

export const metadata: Metadata = {
  metadataBase: new URL(siteConfig.siteUrl),
  title: {
    default: siteConfig.title,
    template: `%s — ${siteConfig.name}`,
  },
  description: siteConfig.description,
  applicationName: siteConfig.name,
  authors: [{ name: siteConfig.developer, url: siteConfig.brandUrl }],
  icons: {
    icon: [{ url: withBasePath("/icons/icon-512.png"), sizes: "512x512", type: "image/png" }],
    apple: [{ url: withBasePath("/icons/icon-512.png"), sizes: "512x512", type: "image/png" }],
  },
};

export const viewport: Viewport = {
  themeColor: [
    { media: "(prefers-color-scheme: light)", color: "#FFFFFF" },
    { media: "(prefers-color-scheme: dark)", color: "#0B0D12" },
  ],
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en" className={inter.variable} suppressHydrationWarning>
      <body className="min-h-screen bg-bg-primary font-sans text-text-primary antialiased">
        <ThemeProvider>
          <MotionProvider>
            <JsonLd data={buildOrganizationJsonLd()} />
            <JsonLd data={buildWebsiteJsonLd()} />
            <div className="flex min-h-screen flex-col">
              <SiteHeader />
              <main id="main-content" className="flex-1">
                <PageTransition>{children}</PageTransition>
              </main>
              <SiteFooter />
            </div>
          </MotionProvider>
        </ThemeProvider>
      </body>
    </html>
  );
}
