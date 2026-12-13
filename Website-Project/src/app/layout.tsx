import type { Metadata, Viewport } from "next";
import { Manrope, Sora } from "next/font/google";
import type { ReactNode } from "react";
import { siteConfig } from "@/config/site";
import { withBasePath } from "@/lib/utils";
import { buildOrganizationJsonLd, buildWebsiteJsonLd } from "@/lib/metadata";
import { ThemeProvider } from "@/components/theme/ThemeProvider";
import { MotionProvider, PageTransition } from "@/components/motion/MotionPrimitives";
import { SiteHeader } from "@/components/layout/SiteHeader";
import { SiteFooter } from "@/components/layout/SiteFooter";
import { JsonLd } from "@/components/ui/JsonLd";
import { MediaProtection } from "@/components/ui/MediaProtection";
import "./globals.css";

const manrope = Manrope({
  subsets: ["latin"],
  weight: ["400", "500", "600"],
  display: "swap",
  variable: "--font-manrope",
});

const sora = Sora({
  subsets: ["latin"],
  weight: ["500", "600", "700"],
  display: "swap",
  variable: "--font-sora",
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
    { media: "(prefers-color-scheme: light)", color: "#FAF9F5" },
    { media: "(prefers-color-scheme: dark)", color: "#0F0F11" },
  ],
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({ children }: { children: ReactNode }) {
  return (
    <html lang="en" className={`${manrope.variable} ${sora.variable}`} suppressHydrationWarning>
      <body className="min-h-screen bg-bg-primary font-sans text-text-primary antialiased">
        <ThemeProvider>
          <MotionProvider>
            <MediaProtection />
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
