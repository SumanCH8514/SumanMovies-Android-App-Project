import Image from "next/image";
import Link from "next/link";
import { ExternalLink, Github } from "lucide-react";
import { androidAppSpecs } from "@/config/product";
import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { withBasePath } from "@/lib/utils";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "About",
  description:
    "About SumanMovies, a SumanOnline Project developed by Suman Chakrabortty using Kotlin, Jetpack Compose, Material 3, and Media3 ExoPlayer.",
  path: "/about",
});

export default function AboutPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "About", path: "/about" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "About" }]} />

        <div className="max-w-3xl">
          <div className="flex items-center gap-4">
            <Image
              src={withBasePath("/branding/app-icon.png")}
              alt="SumanMovies official icon"
              width={56}
              height={56}
              className="h-14 w-14 rounded-[12px] border border-border object-cover"
            />
            <div>
              <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
                {siteConfig.name}
              </h1>
              <p className="text-sm font-medium text-accent">{siteConfig.brandTagline}</p>
            </div>
          </div>

          <p className="mt-6 text-base leading-relaxed text-text-secondary sm:text-lg">
            SumanMovies is a native Android media application developed by{" "}
            <strong className="font-semibold text-text-primary">{siteConfig.developer}</strong>{" "}
            under <strong className="font-semibold text-text-primary">{siteConfig.brand}</strong>.
            It is engineered to deliver a fast, distraction-free media experience without in-app
            advertising.
          </p>
        </div>

        <div className="mt-10 grid grid-cols-1 gap-6 md:grid-cols-2">
          <section className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8">
            <h2 className="text-xl font-semibold text-text-primary">Technology Stack</h2>
            <dl className="mt-5 space-y-3 text-sm">
              <div className="flex justify-between gap-4 border-b border-border pb-2.5">
                <dt className="text-text-muted">Language &amp; UI</dt>
                <dd className="font-medium text-text-primary">
                  Kotlin {androidAppSpecs.kotlinVersion} &middot; Jetpack Compose (Material 3)
                </dd>
              </div>
              <div className="flex justify-between gap-4 border-b border-border pb-2.5">
                <dt className="text-text-muted">Playback Engine</dt>
                <dd className="font-medium text-text-primary">
                  AndroidX Media3 {androidAppSpecs.media3Version} + FFmpeg
                </dd>
              </div>
              <div className="flex justify-between gap-4 border-b border-border pb-2.5">
                <dt className="text-text-muted">Local Storage</dt>
                <dd className="font-medium text-text-primary">
                  Room DB v{androidAppSpecs.roomSchemaVersion} &amp; SharedPreferences
                </dd>
              </div>
              <div className="flex justify-between gap-4 border-b border-border pb-2.5">
                <dt className="text-text-muted">Package ID</dt>
                <dd className="font-mono text-xs font-medium text-text-primary">
                  {androidAppSpecs.packageName}
                </dd>
              </div>
              <div className="flex justify-between gap-4">
                <dt className="text-text-muted">Repository Version</dt>
                <dd className="font-medium text-text-primary">
                  v{androidAppSpecs.repositoryVersionName} (Build{" "}
                  {androidAppSpecs.repositoryVersionCode})
                </dd>
              </div>
            </dl>
          </section>

          <section className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8">
            <h2 className="text-xl font-semibold text-text-primary">Project &amp; Links</h2>
            <p className="mt-3 text-sm leading-relaxed text-text-secondary">
              SumanMovies follows Clean Architecture and MVVM principles, separating UI state,
              repository orchestration, Media3 playback, and background HLS downloading.
            </p>
            <p className="mt-3 text-sm leading-relaxed text-text-secondary">
              Note: No root software license file is currently declared in the main SumanMovies
              repository. Please review the repository before redistributing source code.
            </p>

            <div className="mt-6 flex flex-wrap gap-3">
              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[44px] items-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-4 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <Github className="h-4 w-4" aria-hidden="true" />
                <span>GitHub Repository</span>
              </a>
              <a
                href={siteConfig.brandUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[44px] items-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-4 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <ExternalLink className="h-4 w-4" aria-hidden="true" />
                <span>SumanOnline.Com</span>
              </a>
              <Link
                href="/downloads"
                className="inline-flex min-h-[44px] items-center rounded-[10px] bg-accent-button px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
              >
                Downloads
              </Link>
            </div>
          </section>
        </div>
      </Container>
    </>
  );
}
