import { faqItems } from "@/config/product";
import { buildBreadcrumbJsonLd, buildFaqJsonLd, createPageMetadata } from "@/lib/metadata";
import { FaqAccordion } from "@/components/sections/FaqAccordion";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "FAQ",
  description:
    "Frequently asked questions about SumanMovies: compatibility, ad-free design, offline MP4 downloads, subtitles, Android TV status, and updates.",
  path: "/faq",
});

export default function FaqPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "FAQ", path: "/faq" },
        ])}
      />
      <JsonLd data={buildFaqJsonLd()} />

      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "FAQ" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Frequently Asked Questions
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Search or filter answers about SumanMovies features, Android requirements, offline
            downloads, and updates.
          </p>
        </header>

        <div className="mt-10 max-w-4xl">
          <FaqAccordion items={faqItems} searchable />
        </div>
      </Container>
    </>
  );
}
