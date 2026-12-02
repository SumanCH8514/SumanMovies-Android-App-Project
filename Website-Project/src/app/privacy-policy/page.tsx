import { androidAppSpecs } from "@/config/product";
import { siteConfig } from "@/config/site";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Privacy Policy",
  description:
    "Privacy Policy for the SumanMovies promotional website and Android application, detailing permissions, Firebase sync, and external services.",
  path: "/privacy-policy",
});

export default function PrivacyPolicyPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Privacy Policy", path: "/privacy-policy" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Privacy Policy" }]} />
        <article className="max-w-3xl space-y-8">
          <header>
            <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
              Privacy Policy
            </h1>
            <p className="mt-3 rounded-[10px] border border-amber-500/30 bg-amber-500/10 px-4 py-3 text-xs leading-relaxed text-text-primary">
              Legal Review Notice: This document reflects verified technical behavior observed in
              the repository and should be reviewed by the project owner or legal counsel prior to
              public deployment.
            </p>
          </header>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">1. Promotional Website</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              This website ({siteConfig.name}) is an informational and release distribution portal.
              It does not run third-party advertising networks, behavioral tracking scripts, or
              cross-site tracking cookies. Your theme preference (Light, Dark, or System) is stored
              only in your browser&apos;s localStorage. Server-side requests to the GitHub REST API
              retrieve public release metadata.
            </p>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              2. Android Application Data &amp; Services
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              Based on the Android application configuration, {siteConfig.name} stores watch
              history, favorites, search history, and download records locally on your device using
              Room Database and SharedPreferences. When enabled or signed in, the application
              integrates:
            </p>
            <ul className="list-disc space-y-2 pl-5 text-sm text-text-secondary">
              {androidAppSpecs.externalServices.map((svc) => (
                <li key={svc}>{svc}</li>
              ))}
            </ul>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">
              3. Android Application Permissions
            </h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              The following permissions are declared in{" "}
              <code className="rounded bg-surface px-1.5 py-0.5">AndroidManifest.xml</code>:
            </p>
            <ul className="space-y-2.5 text-sm text-text-secondary">
              {androidAppSpecs.permissions.map((perm) => (
                <li key={perm.name} className="rounded-[8px] border border-border bg-bg-secondary p-3.5">
                  <p className="font-mono text-xs font-semibold text-text-primary">{perm.name}</p>
                  <p className="mt-1 text-xs leading-relaxed text-text-secondary">{perm.purpose}</p>
                </li>
              ))}
            </ul>
          </section>

          <section className="space-y-3">
            <h2 className="text-xl font-semibold text-text-primary">4. Contact &amp; Updates</h2>
            <p className="text-sm leading-relaxed text-text-secondary">
              Privacy questions or requests regarding this policy can be submitted through the{" "}
              <a
                href={siteConfig.githubIssuesUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="font-medium text-accent hover:underline"
              >
                official GitHub repository
              </a>
              .
            </p>
          </section>
        </article>
      </Container>
    </>
  );
}
