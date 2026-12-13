import Link from "next/link";
import { ArrowRight, Shield } from "lucide-react";
import { androidAppSpecs, faqItems } from "@/config/product";
import { siteConfig } from "@/config/site";
import { fetchGitHubReleases } from "@/lib/github";
import { formatReleaseDate } from "@/lib/releases";
import {
  buildFaqJsonLd,
  buildSoftwareAppJsonLd,
  createPageMetadata,
} from "@/lib/metadata";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { HeroShowcase } from "@/components/sections/HeroShowcase";
import { TrustMarquee } from "@/components/sections/TrustMarquee";
import { FeatureGrid } from "@/components/sections/FeatureGrid";
import { ScreenshotsShowcaseStrip } from "@/components/sections/ScreenshotsShowcaseStrip";
import { ProductShowcases } from "@/components/sections/ProductShowcases";
import { DownloadCenterCards } from "@/components/downloads/DownloadCenterCards";
import { ReleaseNotesModal } from "@/components/downloads/ReleaseNotesModal";
import { FaqAccordion } from "@/components/sections/FaqAccordion";
import { StickyMobileDownloadBar } from "@/components/layout/StickyMobileDownloadBar";

export const metadata = createPageMetadata({
  title: siteConfig.title,
  description: siteConfig.description,
  path: "/",
});

export default async function HomePage() {
  const releaseFeed = await fetchGitHubReleases();
  const compactFaq = faqItems.slice(0, 6);
  const versionLabel = releaseFeed.latestStable
    ? `v${releaseFeed.latestStable.version}`
    : `v${androidAppSpecs.repositoryVersionName}`;
  const publishedLabel = releaseFeed.latestStable
    ? formatReleaseDate(releaseFeed.latestStable.publishedAt)
    : "Latest Release";

  return (
    <>
      <JsonLd data={buildSoftwareAppJsonLd(releaseFeed.latestStable)} />
      <JsonLd data={buildFaqJsonLd()} />

      <HeroShowcase releaseFeed={releaseFeed} />

      <TrustMarquee />

      <section className="py-16 md:py-24">
        <Container>
          <div className="surface-panel rounded-3xl p-7 sm:p-10">
            <div className="flex flex-col justify-between gap-6 md:flex-row md:items-center">
              <div className="max-w-2xl">
                <div className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                  <Shield className="h-4 w-4 text-text-primary" aria-hidden="true" />
                  <span>Ad-Free Promise</span>
                </div>
                <h2 className="mt-2.5 font-display text-2xl font-bold tracking-[-0.02em] text-text-primary sm:text-3xl">
                  Entertainment without distractions.
                </h2>
                <p className="mt-3 text-base leading-relaxed text-text-secondary">
                  Enjoy a cleaner viewing experience with a modern player, intuitive controls, and
                  no intrusive in-app advertising. Both the Android app and this official website
                  contain zero ads, zero pop-ups, and zero monetized download links.
                </p>
              </div>
              <Link
                href="/about"
                className="btn-pill-ghost inline-flex min-h-[48px] shrink-0 items-center justify-center gap-2 rounded-full px-6 text-sm font-medium"
              >
                <span>About SumanMovies</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </div>

          <div className="mt-16 md:mt-24">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div className="max-w-2xl">
                <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                  Features
                </p>
                <h2 className="mt-2.5 font-display text-[1.75rem] font-bold leading-tight tracking-[-0.02em] text-text-primary sm:text-4xl">
                  Everything you need to watch.
                </h2>
                <p className="mt-3 text-base text-text-secondary">
                  A clean and powerful entertainment experience built natively for Android.
                </p>
              </div>
              <Link
                href="/features"
                className="inline-flex items-center gap-1.5 text-sm font-medium text-text-primary hover:underline"
              >
                <span>Explore all features</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>

            <div className="mt-8">
              <FeatureGrid limit={6} />
            </div>
          </div>
        </Container>
      </section>

      <ScreenshotsShowcaseStrip />

      <ProductShowcases />

      <section className="py-16 md:py-24">
        <Container>
          <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
            <div className="max-w-2xl">
              <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                Updates &amp; Releases
              </p>
              <h2 className="mt-2.5 font-display text-[1.75rem] font-bold leading-tight tracking-[-0.02em] text-text-primary sm:text-4xl">
                Your next watch is waiting.
              </h2>
              <p className="mt-3 text-base text-text-secondary">
                Download signed production APKs directly from verified GitHub Releases without
                countdowns or third-party redirects.
              </p>
            </div>
            <ReleaseNotesModal versionLabel={versionLabel} publishedLabel={publishedLabel} />
          </div>

          <div className="mt-8">
            <DownloadCenterCards releaseFeed={releaseFeed} />
          </div>
        </Container>
      </section>

      <section className="border-t border-border bg-bg-secondary py-16 md:py-24">
        <Container>
          <div className="grid grid-cols-1 gap-10 lg:grid-cols-12">
            <div className="lg:col-span-4">
              <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
                FAQ
              </p>
              <h2 className="mt-2.5 font-display text-[1.75rem] font-bold tracking-[-0.02em] text-text-primary sm:text-3xl">
                Frequently asked questions
              </h2>
              <p className="mt-3 text-base text-text-secondary">
                Answers about compatibility, offline downloads, Android TV status, and safe
                installation.
              </p>
              <Link
                href="/faq"
                className="mt-5 inline-flex items-center gap-1.5 text-sm font-medium text-text-primary hover:underline"
              >
                <span>View all questions</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>

            <div className="lg:col-span-8">
              <FaqAccordion items={compactFaq} />
            </div>
          </div>
        </Container>
      </section>

      <StickyMobileDownloadBar versionLabel={versionLabel} />
    </>
  );
}
