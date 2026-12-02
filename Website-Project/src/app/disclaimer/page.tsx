import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Disclaimer",
  description:
    "Content, third-party metadata, trademark, and service disclaimer for SumanMovies.",
  path: "/disclaimer",
});

export default function DisclaimerPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Disclaimer", path: "/disclaimer" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Disclaimer" }]} />
        <article className="max-w-3xl space-y-8">
          <header>
            <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
              Content &amp; Service Disclaimer
            </h1>
            <p className="mt-3 rounded-[10px] border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-xs leading-relaxed text-text-primary">
              Legal Review Notice: This disclaimer should be reviewed by the project owner or legal
              counsel prior to public deployment.
            </p>
          </header>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              1. No Media Hosting on This Website
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              The {siteConfig.name} promotional website does not host, store, transcode, or serve
              movies, series, anime, or live television streams. Its sole purpose is software
              documentation and official APK release distribution.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              2. Third-Party Metadata &amp; Trademarks
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              All third-party movie titles, artwork, metadata, and trademarks referenced within the
              Android application (including metadata retrieved from TMDB, AniList, or TheIntroDB)
              remain the property of their respective owners. {siteConfig.brand} claims no
              ownership over third-party media assets or trademarks.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">3. Authorized Access</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              Playback and offline download features are intended strictly for media that users are
              legally authorized to access.
            </p>
          </section>
        </article>
      </Container>
    </>
  );
}
