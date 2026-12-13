"use client";

import { useEffect, useState } from "react";
import Image from "next/image";
import { ChevronLeft, ChevronRight, Expand, Monitor, Smartphone, X } from "lucide-react";
import type { ScreenshotEntry } from "@/types";
import { cn, withBasePath } from "@/lib/utils";

export function ScreenshotGallery({ entries }: { entries: ScreenshotEntry[] }) {
  const categories = ["All", ...Array.from(new Set(entries.map((item) => item.category)))];
  const [selectedCategory, setSelectedCategory] = useState("All");
  const [activeIndex, setActiveIndex] = useState<number | null>(null);

  const filtered =
    selectedCategory === "All"
      ? entries
      : entries.filter((item) => item.category === selectedCategory);

  useEffect(() => {
    if (activeIndex === null) return;

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setActiveIndex(null);
      } else if (event.key === "ArrowRight") {
        setActiveIndex((prev) => (prev === null ? null : (prev + 1) % filtered.length));
      } else if (event.key === "ArrowLeft") {
        setActiveIndex((prev) =>
          prev === null ? null : (prev - 1 + filtered.length) % filtered.length
        );
      }
    };

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", handleKeyDown);

    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [activeIndex, filtered.length]);

  const activeEntry = activeIndex !== null ? filtered[activeIndex] ?? null : null;

  return (
    <div>
      <div
        role="tablist"
        aria-label="Screenshot categories"
        className="mb-8 flex gap-2 overflow-x-auto pb-2"
      >
        {categories.map((category) => {
          const isActive = selectedCategory === category;
          return (
            <button
              key={category}
              type="button"
              role="tab"
              aria-selected={isActive}
              onClick={() => {
                setSelectedCategory(category);
                setActiveIndex(null);
              }}
              className={cn(
                "inline-flex min-h-[40px] shrink-0 items-center rounded-[8px] border px-3.5 text-sm font-medium transition-colors duration-150",
                isActive
                  ? "border-accent bg-accent-button text-accent-foreground"
                  : "border-border bg-bg-secondary text-text-secondary hover:bg-surface hover:text-text-primary"
              )}
            >
              {category}
            </button>
          );
        })}
      </div>

      <div className="grid grid-cols-1 gap-6 sm:grid-cols-2 lg:grid-cols-3">
        {filtered.map((entry, idx) => {
          const isLandscape = entry.aspectRatio === "landscape";
          return (
            <article
              key={entry.id}
              className="surface-panel flex flex-col overflow-hidden rounded-3xl transition-colors duration-200 hover:border-text-muted/30"
            >
              <button
                type="button"
                onClick={() => setActiveIndex(idx)}
                className={cn(
                  "group relative flex w-full items-center justify-center overflow-hidden border-b border-border bg-bg-secondary/80 p-5 text-left",
                  isLandscape ? "aspect-[16/10] sm:h-[340px] sm:aspect-auto" : "h-[340px]"
                )}
                aria-label={`Preview ${entry.title}`}
              >
                {entry.imageSrc ? (
                  isLandscape ? (
                    <div className="phone-frame w-full rounded-[1.25rem] p-1.5 transition-transform duration-300 group-hover:scale-[1.02]">
                      <div className="relative aspect-[20/9] w-full overflow-hidden rounded-[0.95rem] bg-black">
                        <Image
                          src={withBasePath(entry.imageSrc)}
                          alt={entry.alt}
                          fill
                          sizes="(max-width: 768px) 100vw, (max-width: 1280px) 50vw, 33vw"
                          className="object-contain"
                        />
                      </div>
                    </div>
                  ) : (
                    <div className="phone-frame h-full aspect-[9/20] rounded-[1.5rem] p-1.5 transition-transform duration-300 group-hover:scale-[1.02]">
                      <div className="relative h-full w-full overflow-hidden rounded-[1.2rem] bg-black">
                        <Image
                          src={withBasePath(entry.imageSrc)}
                          alt={entry.alt}
                          fill
                          sizes="(max-width: 768px) 200px, 220px"
                          className="object-contain"
                        />
                      </div>
                    </div>
                  )
                ) : (
                  <div className="flex h-full w-full flex-col items-center justify-center gap-2.5 p-6 text-center">
                    {isLandscape ? (
                      <Monitor className="h-8 w-8 text-text-muted" aria-hidden="true" />
                    ) : (
                      <Smartphone className="h-8 w-8 text-text-muted" aria-hidden="true" />
                    )}
                    <span className="rounded-[6px] border border-border bg-surface px-2.5 py-1 text-xs font-medium text-text-secondary">
                      Awaiting Device Capture
                    </span>
                    <span className="text-xs text-text-muted">
                      {isLandscape ? "20:9 Landscape" : "9:20 Portrait"} slot
                    </span>
                  </div>
                )}

                <span className="absolute right-3 top-3 inline-flex h-8 w-8 items-center justify-center rounded-full border border-border bg-bg-primary/90 text-text-primary opacity-0 transition-opacity duration-150 group-hover:opacity-100">
                  <Expand className="h-4 w-4" aria-hidden="true" />
                </span>
              </button>

              <div className="flex flex-1 flex-col justify-between p-5">
                <div>
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-xs font-semibold uppercase tracking-wider text-text-muted">
                      {entry.category}
                    </span>
                    <span className="text-xs uppercase text-text-muted">{entry.platform}</span>
                  </div>
                  <h3 className="mt-1.5 font-display text-base font-semibold text-text-primary">
                    {entry.title}
                  </h3>
                  <p className="mt-1.5 text-sm leading-relaxed text-text-secondary">
                    {entry.description}
                  </p>
                </div>
              </div>
            </article>
          );
        })}
      </div>

      {activeEntry && activeIndex !== null && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-label={activeEntry.title}
          onClick={() => setActiveIndex(null)}
        >
          <div
            className="relative w-full max-w-4xl overflow-hidden rounded-card border border-border bg-bg-primary p-5 shadow-2xl sm:p-6"
            onClick={(event) => event.stopPropagation()}
          >
            <div className="flex items-center justify-between gap-4 border-b border-border pb-4">
              <div>
                <p className="text-xs font-medium text-accent">{activeEntry.category}</p>
                <h2 className="text-lg font-semibold text-text-primary">{activeEntry.title}</h2>
              </div>
              <button
                type="button"
                onClick={() => setActiveIndex(null)}
                aria-label="Close preview"
                className="inline-flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-bg-secondary text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <X className="h-5 w-5" aria-hidden="true" />
              </button>
            </div>

            <div
              className={cn(
                "relative mt-5 flex w-full items-center justify-center overflow-hidden rounded-2xl border border-border bg-black",
                activeEntry.aspectRatio === "landscape"
                  ? "aspect-[20/9]"
                  : "mx-auto h-[62vh] max-h-[580px] aspect-[9/20]"
              )}
            >
              {activeEntry.imageSrc ? (
                <Image
                  src={withBasePath(activeEntry.imageSrc)}
                  alt={activeEntry.alt}
                  fill
                  className="object-contain"
                />
              ) : (
                <div className="flex flex-col items-center justify-center gap-3 p-8 text-center">
                  {activeEntry.aspectRatio === "landscape" ? (
                    <Monitor className="h-10 w-10 text-text-muted" aria-hidden="true" />
                  ) : (
                    <Smartphone className="h-10 w-10 text-text-muted" aria-hidden="true" />
                  )}
                  <p className="text-sm font-medium text-text-primary">
                    Screenshot asset pending capture
                  </p>
                  <p className="max-w-md text-xs text-text-muted">
                    Place verified device screenshots inside{" "}
                    <code className="rounded bg-surface px-1.5 py-0.5">
                      public/screenshots/{activeEntry.platform}/
                    </code>{" "}
                    and map them in <code className="rounded bg-surface px-1.5 py-0.5">src/config/product.ts</code>.
                  </p>
                </div>
              )}
            </div>

            <div className="mt-5 flex items-center justify-between gap-4">
              <p className="text-sm text-text-secondary">{activeEntry.description}</p>
              <div className="flex shrink-0 items-center gap-2">
                <button
                  type="button"
                  onClick={() =>
                    setActiveIndex((activeIndex - 1 + filtered.length) % filtered.length)
                  }
                  aria-label="Previous screenshot"
                  className="inline-flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-bg-secondary text-text-primary hover:bg-surface"
                >
                  <ChevronLeft className="h-4 w-4" aria-hidden="true" />
                </button>
                <button
                  type="button"
                  onClick={() => setActiveIndex((activeIndex + 1) % filtered.length)}
                  aria-label="Next screenshot"
                  className="inline-flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-bg-secondary text-text-primary hover:bg-surface"
                >
                  <ChevronRight className="h-4 w-4" aria-hidden="true" />
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
