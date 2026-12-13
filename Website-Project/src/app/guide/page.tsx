import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";
import { UserGuideViewer } from "@/components/guide/UserGuideViewer";

export const metadata = createPageMetadata({
  title: "User Guide",
  description:
    "Interactive walkthrough of SumanMovies: Home discovery, Content Details, Media3 Video Player, Quality & Servers, Offline Downloads, and Anime Hub.",
  path: "/guide",
});

export default function UserGuidePage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "User Guide", path: "/guide" },
        ])}
      />
      <Container className="py-10 md:py-16">
        <header className="mx-auto mb-7 max-w-xl text-center sm:mb-9">
          <p className="text-[11px] font-semibold uppercase tracking-[0.2em] text-text-muted">
            App Guide
          </p>
          <h1 className="mt-2 font-display text-[1.85rem] font-bold tracking-[-0.02em] text-text-primary sm:text-4xl">
            How to use SumanMovies
          </h1>
          <p className="mt-2.5 text-sm leading-relaxed text-text-secondary sm:text-base">
            Everything you need to navigate, stream, customize, and watch offline.
          </p>
        </header>

        <UserGuideViewer />
      </Container>
    </>
  );
}
