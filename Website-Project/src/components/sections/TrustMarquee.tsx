import { Check } from "lucide-react";
import { trustAttributes } from "@/config/product";

function MarqueeItems({ ariaHidden = false }: { ariaHidden?: boolean }) {
  return (
    <ul
      aria-hidden={ariaHidden}
      className="flex shrink-0 items-center gap-8 pr-8 sm:gap-12 sm:pr-12"
    >
      {trustAttributes.map((attr) => (
        <li
          key={attr}
          className="flex items-center gap-2.5 whitespace-nowrap text-xs font-medium tracking-wide text-text-secondary sm:text-sm"
        >
          <span className="flex h-5 w-5 items-center justify-center rounded-full border border-border bg-surface text-accent">
            <Check className="h-3 w-3" aria-hidden="true" />
          </span>
          <span>{attr}</span>
        </li>
      ))}
    </ul>
  );
}

export function TrustMarquee() {
  return (
    <section
      aria-label="Key product highlights"
      className="border-b border-border bg-bg-secondary py-4"
    >
      <div className="marquee-wrapper marquee-mask mx-auto max-w-container overflow-hidden px-5 md:px-8">
        <div className="marquee-track">
          <MarqueeItems />
          <MarqueeItems ariaHidden />
        </div>
      </div>
    </section>
  );
}
