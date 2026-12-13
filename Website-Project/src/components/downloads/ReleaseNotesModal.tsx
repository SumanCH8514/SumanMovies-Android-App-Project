"use client";

import { useEffect, useState } from "react";
import Link from "next/link";
import { ArrowRight, Sparkles, X } from "lucide-react";
import { repositoryChangelog } from "@/config/product";

interface ReleaseNotesModalProps {
  versionLabel: string;
  publishedLabel: string;
}

export function ReleaseNotesModal({ versionLabel, publishedLabel }: ReleaseNotesModalProps) {
  const [open, setOpen] = useState(false);
  const latestEntry = repositoryChangelog[0];

  useEffect(() => {
    if (!open) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setOpen(false);
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [open]);

  if (!latestEntry) return null;

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen(true)}
        className="btn-pill-ghost inline-flex min-h-[42px] items-center gap-2 rounded-full px-4 text-xs font-semibold"
      >
        <Sparkles className="h-3.5 w-3.5" aria-hidden="true" />
        <span>What&apos;s new in {versionLabel}</span>
        <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
      </button>

      {open && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="release-modal-title"
        >
          <div
            className="fixed inset-0 bg-black/70 backdrop-blur-sm"
            onClick={() => setOpen(false)}
            aria-hidden="true"
          />

          <div className="surface-panel relative z-10 max-h-[85vh] w-full max-w-lg overflow-y-auto rounded-3xl p-6 sm:p-8">
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-xs font-semibold uppercase tracking-[0.16em] text-text-muted">
                  Release Highlights &middot; {publishedLabel}
                </p>
                <h3
                  id="release-modal-title"
                  className="mt-1.5 font-display text-xl font-bold text-text-primary sm:text-2xl"
                >
                  SumanMovies {versionLabel}
                </h3>
              </div>
              <button
                type="button"
                onClick={() => setOpen(false)}
                aria-label="Close release notes"
                className="inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-border bg-surface text-text-secondary transition-colors hover:text-text-primary"
              >
                <X className="h-4 w-4" aria-hidden="true" />
              </button>
            </div>

            <p className="mt-4 text-sm leading-relaxed text-text-secondary">
              {latestEntry.summary}
            </p>

            {latestEntry.added.length > 0 && (
              <div className="mt-5">
                <p className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                  Added
                </p>
                <ul className="mt-2 space-y-2">
                  {latestEntry.added.map((item) => (
                    <li key={item} className="flex items-start gap-2.5 text-sm text-text-primary">
                      <span
                        className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-text-primary"
                        aria-hidden="true"
                      />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            {latestEntry.fixed.length > 0 && (
              <div className="mt-5">
                <p className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                  Fixes &amp; Improvements
                </p>
                <ul className="mt-2 space-y-2">
                  {latestEntry.fixed.map((item) => (
                    <li
                      key={item}
                      className="flex items-start gap-2.5 text-sm text-text-secondary"
                    >
                      <span
                        className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-text-muted"
                        aria-hidden="true"
                      />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <div className="mt-7 flex flex-wrap items-center justify-between gap-3 border-t border-border pt-5">
              <Link
                href="/changelog"
                onClick={() => setOpen(false)}
                className="text-xs font-semibold text-text-secondary underline-offset-4 hover:text-text-primary hover:underline"
              >
                View full changelog
              </Link>
              <Link
                href="/downloads"
                onClick={() => setOpen(false)}
                className="btn-pill-primary inline-flex min-h-[42px] items-center gap-2 rounded-full px-5 text-xs font-semibold"
              >
                <span>Download {versionLabel}</span>
              </Link>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
