import type { Metadata } from "next";
import { Suspense } from "react";
import { ShareContentClient } from "@/components/share/ShareContentClient";

const BRAND_ICON =
  "https://cdn.photos.sumanonline.com/R29vZ2xl/AVvXsEjOBsZegZgVmfO_IywlUkERPXNlTllsNJUY3YiOACh7O8_5mMkJ6a98DdwvROninbaPBP6P-S0IZKBt_B8f5L8ITG85me3nvVEj4nAiz84QWnFGo-1sgwodJM3W-3ssn7szcItCHV6f7CMXxPtuWbkT3wMK1fQsiNrv60chhOu8HZNgu2AyHxYRSp6LBCk/s400/SumanMovies%20Cinematic%20App%20Icon.png";

export const metadata: Metadata = {
  title: "Watch on SumanMovies",
  description:
    "Open this title directly in the SumanMovies Android app or download the latest signed release from GitHub.",
  robots: { index: false, follow: true },
  openGraph: {
    siteName: "SumanMovies",
    type: "website",
    title: "Watch on SumanMovies",
    description:
      "Stream movies, series, and anime in HD with multi-server playback, Chromecast, and offline downloads on SumanMovies.",
    images: [{ url: BRAND_ICON, alt: "SumanMovies" }],
  },
  twitter: {
    card: "summary_large_image",
    title: "Watch on SumanMovies",
    description:
      "Open this title directly in the SumanMovies Android app or download the latest signed release from GitHub.",
    images: [BRAND_ICON],
  },
};

export default function SharePage() {
  return (
    <Suspense
      fallback={
        <div className="flex min-h-[70vh] items-center justify-center bg-bg-primary text-text-secondary">
          Loading shared title...
        </div>
      }
    >
      <ShareContentClient />
    </Suspense>
  );
}
