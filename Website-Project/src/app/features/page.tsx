import { FeatureGrid } from "@/components/sections/FeatureGrid";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";

export const metadata = createPageMetadata({
  title: "Features",
  description:
    "Explore verified SumanMovies features: Media3 ExoPlayer 1.5.0 playback, segmented HLS-to-MP4 offline downloads, AniList anime hub, Live TV, and custom themes.",
  path: "/features",
});

export default function FeaturesPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Features", path: "/features" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Features" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Application Features
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Every capability listed below is verified directly against the SumanMovies Android
            codebase. Play and download only media you are authorized to access.
          </p>
        </header>

        <div className="mt-12">
          <FeatureGrid grouped />
        </div>
      </Container>
    </>
  );
}
