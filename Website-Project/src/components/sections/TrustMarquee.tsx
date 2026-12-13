const marqueeGenres = [
  "MOVIES",
  "WEB SERIES",
  "ANIME",
  "LIVE TV",
  "OFFLINE MP4",
  "MEDIA3 1.5.0",
  "ANDROID TV",
  "CHROMECAST",
  "MULTI-AUDIO",
  "ZERO ADS",
];

function MarqueeItems({ ariaHidden = false }: { ariaHidden?: boolean }) {
  return (
    <ul
      aria-hidden={ariaHidden}
      className="flex shrink-0 items-center gap-6 pr-6 sm:gap-9 sm:pr-9"
    >
      {marqueeGenres.map((label) => (
        <li
          key={label}
          className="flex items-center gap-6 whitespace-nowrap font-display text-[11px] font-semibold uppercase tracking-[0.2em] text-text-muted sm:gap-9 sm:text-xs"
        >
          <span>{label}</span>
          <span aria-hidden="true" className="text-text-muted/50">
            +
          </span>
        </li>
      ))}
    </ul>
  );
}

export function TrustMarquee() {
  return (
    <section
      aria-label="Key product highlights"
      className="border-b border-border bg-bg-secondary/70 py-3.5"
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
