import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Terms and Conditions",
  description:
    "Terms and Conditions governing use of the SumanMovies website, APK distribution, and user responsibilities.",
  path: "/terms",
});

export default function TermsPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Terms and Conditions", path: "/terms" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Terms and Conditions" }]} />
        <article className="max-w-3xl space-y-8">
          <header>
            <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
              Terms and Conditions
            </h1>
            <p className="mt-3 rounded-[10px] border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-xs leading-relaxed text-text-primary">
              Legal Review Notice: These terms should be reviewed by the project owner or legal
              counsel before public deployment.
            </p>
          </header>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">1. Scope of Service</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              This website provides documentation, release metadata, and links to official{" "}
              {siteConfig.name} Android APK builds hosted on GitHub Releases. This website does
              not host, stream, or distribute video files.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">2. User Responsibilities</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              Users are solely responsible for ensuring they have the legal right and authorization
              to access, stream, or download any media content through the {siteConfig.name}{" "}
              Android application in accordance with applicable local laws.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              3. Software Distribution &amp; Warranty
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              {siteConfig.name} is provided free of charge on an &ldquo;as is&rdquo; and &ldquo;as
              available&rdquo; basis without warranties of any kind. Download APK packages only
              from this official website or the official GitHub Releases repository.
            </p>
          </section>
        </article>
      </Container>
    </>
  );
}
