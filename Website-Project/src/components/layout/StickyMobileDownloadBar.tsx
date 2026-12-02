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
    <div className="fixed inset-x-0 bottom-0 z-30 border-t border-border bg-bg-primary/95 px-5 py-3 backdrop-blur-md md:hidden">
      <div className="flex items-center justify-between gap-3">
        <div className="min-w-0">
          <p className="truncate text-sm font-semibold text-text-primary">SumanMovies</p>
          <p className="truncate text-xs text-text-muted">{versionLabel} &middot; Ad-free</p>
        </div>
        <Link
          href="/downloads"
          className="inline-flex min-h-[44px] shrink-0 items-center gap-2 rounded-[10px] bg-accent-button px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
        >
          <Download className="h-4 w-4" aria-hidden="true" />
          <span>Download</span>
        </Link>
      </div>
    </div>
  );
}
