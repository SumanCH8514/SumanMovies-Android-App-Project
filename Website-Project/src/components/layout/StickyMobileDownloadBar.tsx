"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { Download } from "lucide-react";

export function StickyMobileDownloadBar({ versionLabel }: { versionLabel: string }) {
  const [visible, setVisible] = useState(false);

  useEffect(() => {
    const onScroll = () => {
      setVisible(window.scrollY > 520);
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

  if (!visible) return null;

  return (
    <div className="fixed inset-x-3 bottom-3 z-30 rounded-2xl border border-border bg-bg-primary/90 px-4 py-2.5 shadow-lg backdrop-blur-xl md:hidden">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <p className="truncate font-display text-sm font-semibold text-text-primary">
            SumanMovies
          </p>
          <p className="truncate text-xs text-text-muted">
            {versionLabel} &middot; Android 8.0+ &middot; Free
          </p>
        </div>
        <Link
          href="/downloads"
          className="btn-pill-primary inline-flex min-h-[40px] shrink-0 items-center gap-1.5 rounded-full px-4 text-xs font-semibold"
        >
          <Download className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Download</span>
        </Link>
      </div>
    </div>
  );
}
