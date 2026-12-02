import Link from "next/link";
import { ArrowRight, Check, Shield } from "lucide-react";
import { faqItems, trustAttributes } from "@/config/product";
import { siteConfig } from "@/config/site";
import { fetchGitHubReleases } from "@/lib/github";
import {
  buildFaqJsonLd,
  buildSoftwareAppJsonLd,
  createPageMetadata,
} from "@/lib/metadata";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { HeroShowcase } from "@/components/sections/HeroShowcase";
import { FeatureGrid } from "@/components/sections/FeatureGrid";
import { ProductShowcases } from "@/components/sections/ProductShowcases";
import { DownloadCenterCards } from "@/components/downloads/DownloadCenterCards";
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
    : "v1.2.0";

  return (
    <>
      <JsonLd data={buildSoftwareAppJsonLd(releaseFeed.latestStable)} />
      <JsonLd data={buildFaqJsonLd()} />

      <HeroShowcase releaseFeed={releaseFeed} />

      <section aria-label="Key product highlights" className="border-b border-border bg-bg-secondary py-5">
        <Container>
          <ul className="flex flex-wrap items-center justify-between gap-x-6 gap-y-3">
            {trustAttributes.map((attr) => (
              <li
                key={attr}
                className="flex items-center gap-2 text-sm font-medium text-text-secondary"
              >
                <Check className="h-4 w-4 shrink-0 text-accent" aria-hidden="true" />
                <span>{attr}</span>
              </li>
            ))}
          </ul>
        </Container>
      </section>

      <section className="py-16 md:py-24">
        <Container>
          <div className="rounded-card border border-border bg-surface-elevated p-8 sm:p-10">
            <div className="flex flex-col justify-between gap-6 md:flex-row md:items-center">
              <div className="max-w-2xl">
                <div className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-accent">
                  <Shield className="h-4 w-4" aria-hidden="true" />
                  <span>Ad-Free Promise</span>
                </div>
                <h2 className="mt-2 text-2xl font-bold tracking-tight text-text-primary sm:text-3xl">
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
                className="inline-flex min-h-[48px] shrink-0 items-center justify-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-5 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <span>About SumanMovies</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </div>

          <div className="mt-16 md:mt-24">
            <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-end">
              <div className="max-w-2xl">
                <h2 className="text-[28px] font-bold tracking-tight text-text-primary sm:text-4xl">
                  Core capabilities
                </h2>
                <p className="mt-3 text-base text-text-secondary">
                  Verified features built directly into the SumanMovies Android application.
                </p>
              </div>
              <Link
                href="/features"
                className="inline-flex items-center gap-1.5 text-sm font-medium text-accent hover:underline"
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

      <ProductShowcases />

      <section className="py-16 md:py-24">
        <Container>
          <div className="max-w-2xl">
            <h2 className="text-[28px] font-bold tracking-tight text-text-primary sm:text-4xl">
              Official Android Downloads
            </h2>
            <p className="mt-3 text-base text-text-secondary">
              Download signed production APKs directly from verified GitHub Releases without
              countdowns or third-party redirects.
            </p>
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
              <h2 className="text-[28px] font-bold tracking-tight text-text-primary sm:text-3xl">
                Frequently asked questions
              </h2>
              <p className="mt-3 text-base text-text-secondary">
                Answers about compatibility, offline downloads, Android TV status, and safe
                installation.
              </p>
              <Link
                href="/faq"
                className="mt-5 inline-flex items-center gap-1.5 text-sm font-medium text-accent hover:underline"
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
