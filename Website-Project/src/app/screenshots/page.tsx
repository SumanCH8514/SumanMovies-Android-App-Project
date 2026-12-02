import { screenshotEntries } from "@/config/product";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { ScreenshotGallery } from "@/components/gallery/ScreenshotGallery";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Screenshots",
  description:
    "Explore the SumanMovies Android interface gallery across Home, Details, Media3 Video Player, Quality Drawer, Downloads, Live TV, and Anime.",
  path: "/screenshots",
});

export default function ScreenshotsPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Screenshots", path: "/screenshots" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Screenshots" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Application Screenshots
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Organized preview slots mapped to the implemented screens in the SumanMovies Android
            application. Device-captured WebP/AVIF screenshots drop directly into{" "}
            <code className="rounded bg-surface px-1.5 py-0.5 text-sm">
              public/screenshots/
            </code>
            .
          </p>
        </header>

        <div className="mt-10">
          <ScreenshotGallery entries={screenshotEntries} />
        </div>
      </Container>
    </>
  );
}
