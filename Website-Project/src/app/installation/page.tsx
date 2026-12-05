import Link from "next/link";
import { AlertTriangle, ShieldCheck, Smartphone, Tv } from "lucide-react";
import { androidAppSpecs } from "@/config/product";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Installation Guide",
  description:
    "Step-by-step installation guide for SumanMovies on Android phones and tablets, plus Android TV status and troubleshooting.",
  path: "/installation",
});

const mobileSteps = [
  {
    step: "1",
    title: "Download the official signed APK",
    detail:
      "Visit the Downloads page or official GitHub Releases and download the signed release APK for Android Mobile & Tablet.",
  },
  {
    step: "2",
    title: "Verify version and integrity",
    detail:
      "Confirm the version number, file size, and SHA-256 digest (when provided) match the official release entry.",
  },
  {
    step: "3",
    title: "Open the downloaded APK",
    detail:
      "Tap the completed download notification or locate the APK inside your device's Downloads folder.",
  },
  {
    step: "4",
    title: "Allow installation from this source",
    detail:
      "Android may prompt you to allow app installation from your browser or file manager. Grant permission for that specific source while keeping Google Play Protect enabled.",
  },
  {
    step: "5",
    title: "Install and launch SumanMovies",
    detail:
      "Complete the system installer prompt and open SumanMovies from your app launcher.",
  },
];

export default function InstallationPage() {
  return (
    <>
      <JsonLd
        data={buildBreadcrumbJsonLd([
          { name: "Home", path: "/" },
          { name: "Installation Guide", path: "/installation" },
        ])}
      />
      <Container className="py-12 md:py-16">
        <Breadcrumbs items={[{ label: "Installation Guide" }]} />
        <header className="max-w-3xl">
          <h1 className="text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
            Installation Guide
          </h1>
          <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
            Follow these steps to safely install SumanMovies on compatible Android devices.
          </p>
        </header>

        <div className="mt-10 grid grid-cols-1 gap-8 lg:grid-cols-2">
          <section
            id="mobile"
            className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8"
          >
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                <Smartphone className="h-5 w-5" aria-hidden="true" />
              </div>
              <div>
                <h2 className="text-xl font-semibold text-text-primary">
                  Android Mobile &amp; Tablet
                </h2>
                <p className="text-xs text-text-muted">
                  Requires {androidAppSpecs.minAndroidVersion}
                </p>
              </div>
            </div>

            <ol className="mt-6 space-y-5">
              {mobileSteps.map((item) => (
                <li key={item.step} className="flex items-start gap-3.5">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-[8px] border border-border bg-surface text-xs font-semibold text-accent">
                    {item.step}
                  </span>
                  <div>
                    <h3 className="text-sm font-semibold text-text-primary">{item.title}</h3>
                    <p className="mt-1 text-sm leading-relaxed text-text-secondary">
                      {item.detail}
                    </p>
                  </div>
                </li>
              ))}
            </ol>

            <div className="mt-6 flex items-start gap-2.5 rounded-[10px] border border-border bg-bg-secondary p-4 text-xs leading-relaxed text-text-secondary">
              <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-accent" aria-hidden="true" />
              <p>
                Always keep Google Play Protect and built-in Android security protections active.
                Never disable device-wide security protections to install an APK.
              </p>
            </div>
          </section>

          <section
            id="tv"
            className="rounded-card border border-border bg-surface-elevated p-6 sm:p-8"
          >
            <div className="flex items-center gap-3">
              <div className="flex h-11 w-11 items-center justify-center rounded-[10px] border border-border bg-surface text-accent">
                <Tv className="h-5 w-5" aria-hidden="true" />
              </div>
              <div>
                <h2 className="text-xl font-semibold text-text-primary">Android TV Status</h2>
                <p className="text-xs text-text-muted">
                  Compatibility status from AndroidManifest.xml
                </p>
              </div>
            </div>

            <div className="mt-6 rounded-[10px] border border-border bg-bg-secondary p-5">
              <p className="text-sm font-semibold text-text-primary">
                Dedicated Android TV &amp; Google TV build available
              </p>
              <p className="mt-2 text-sm leading-relaxed text-text-secondary">
                {androidAppSpecs.tvSupport.explanation}
              </p>
              <ol className="mt-3 list-decimal space-y-1.5 pl-5 text-sm leading-relaxed text-text-secondary">
                <li>Download the <code className="font-mono text-xs">SumanMovies-TV</code> APK from the Downloads page or GitHub Releases.</li>
                <li>Transfer via USB drive, ADB (<code className="font-mono text-xs">adb install</code>), or the Downloader app on your Android TV.</li>
                <li>Allow installation from unknown sources for your file manager or Downloader, then launch SumanMovies TV from the Leanback home row.</li>
              </ol>
            </div>

            <div className="mt-8">
              <h3 className="flex items-center gap-2 text-base font-semibold text-text-primary">
                <AlertTriangle className="h-4 w-4 text-accent" aria-hidden="true" />
                <span>Troubleshooting Common Issues</span>
              </h3>
              <dl className="mt-4 space-y-4 text-sm">
                <div>
                  <dt className="font-semibold text-text-primary">App not installed / conflict</dt>
                  <dd className="mt-1 text-text-secondary">
                    If you previously installed a debug or differently signed build, uninstall the
                    previous build first before installing an official signed release.
                  </dd>
                </div>
                <div>
                  <dt className="font-semibold text-text-primary">Parsing package error</dt>
                  <dd className="mt-1 text-text-secondary">
                    Confirm your device runs Android 8.0 (API 26) or newer and re-download the APK
                    to ensure the file is not incomplete.
                  </dd>
                </div>
                <div>
                  <dt className="font-semibold text-text-primary">Insufficient storage</dt>
                  <dd className="mt-1 text-text-secondary">
                    Ensure enough free internal storage is available for the application package and
                    offline downloaded media.
                  </dd>
                </div>
              </dl>
            </div>

            <div className="mt-6 border-t border-border pt-5">
              <Link
                href="/downloads"
                className="text-sm font-medium text-accent hover:underline"
              >
                Return to Downloads
              </Link>
            </div>
          </section>
        </div>
      </Container>
    </>
  );
}
