import Link from "next/link";
import {
  AlertTriangle,
  ArrowRight,
  Download,
  ShieldCheck,
  Smartphone,
  Terminal,
  Tv,
} from "lucide-react";
import { androidAppSpecs } from "@/config/product";
import { buildBreadcrumbJsonLd, createPageMetadata } from "@/lib/metadata";
import { Breadcrumbs } from "@/components/ui/Breadcrumbs";
import { Container } from "@/components/ui/Container";
import { JsonLd } from "@/components/ui/JsonLd";

export const metadata = createPageMetadata({
  title: "Installation Guide",
  description:
    "Step-by-step installation guide for SumanMovies on Android phones and tablets, plus Android TV setup and troubleshooting.",
  path: "/installation",
});

const mobileSteps = [
  {
    step: "01",
    title: "Download the official signed APK",
    detail:
      "Visit the Downloads page or official GitHub Releases and download the latest signed release APK for Android Mobile & Tablet.",
  },
  {
    step: "02",
    title: "Verify version and integrity",
    detail:
      "Confirm the version number, file size, and SHA-256 digest match the official release entry before installing.",
  },
  {
    step: "03",
    title: "Open the downloaded package",
    detail:
      "Tap the completed download notification or locate the APK inside your device's Downloads folder.",
  },
  {
    step: "04",
    title: "Allow installation from this source",
    detail:
      "Android will prompt you to allow app installation from your browser or file manager. Grant permission for that source while keeping Google Play Protect enabled.",
  },
  {
    step: "05",
    title: "Install and launch SumanMovies",
    detail:
      "Complete the system installer prompt and open SumanMovies from your app drawer.",
  },
];

const tvSteps = [
  {
    step: "01",
    title: "Download the Android TV build",
    detail:
      "Get the dedicated SumanMovies-TV APK from the Downloads page or GitHub Releases.",
  },
  {
    step: "02",
    title: "Transfer or sideload to your TV",
    detail:
      "Send the APK over USB drive, the Downloader app on Google TV / Android TV, or install directly over ADB.",
  },
  {
    step: "03",
    title: "Launch from the Leanback row",
    detail:
      "Grant unknown-source permission for your TV file manager, complete installation, and open SumanMovies TV with your remote.",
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

        <header className="flex flex-col justify-between gap-6 border-b border-border pb-8 md:flex-row md:items-end">
          <div className="max-w-2xl">
            <p className="text-xs font-semibold uppercase tracking-[0.18em] text-text-muted">
              Setup &amp; Verification
            </p>
            <h1 className="mt-2.5 font-display text-3xl font-bold tracking-[-0.02em] text-text-primary sm:text-4xl">
              Installation Guide
            </h1>
            <p className="mt-3 text-base leading-relaxed text-text-secondary sm:text-lg">
              Follow these steps to safely install SumanMovies on Android phones, tablets, and
              Android TV devices.
            </p>
          </div>

          <div className="flex flex-nowrap items-center gap-2 overflow-x-auto [scrollbar-width:none] sm:flex-wrap [&::-webkit-scrollbar]:hidden">
            <a
              href="#mobile"
              className="btn-pill-ghost inline-flex min-h-[38px] shrink-0 items-center whitespace-nowrap rounded-full px-3.5 text-xs font-semibold sm:min-h-[40px] sm:px-4"
            >
              Mobile
            </a>
            <a
              href="#tv"
              className="btn-pill-ghost inline-flex min-h-[38px] shrink-0 items-center whitespace-nowrap rounded-full px-3.5 text-xs font-semibold sm:min-h-[40px] sm:px-4"
            >
              Android TV
            </a>
            <Link
              href="/downloads"
              className="btn-pill-primary inline-flex min-h-[38px] shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full px-4 text-xs font-semibold sm:min-h-[40px] sm:gap-2 sm:px-5"
            >
              <Download className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              <span>Downloads</span>
            </Link>
          </div>
        </header>

        <div className="mt-8 grid grid-cols-1 gap-6 sm:mt-10 sm:gap-8 lg:grid-cols-2">
          <section id="mobile" className="surface-panel rounded-3xl p-5 sm:p-8">
            <div className="flex items-center justify-between gap-2.5 border-b border-border pb-4 sm:pb-5">
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-border bg-surface text-text-primary sm:h-11 sm:w-11">
                  <Smartphone className="h-5 w-5" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <h2 className="truncate font-display text-base font-semibold text-text-primary sm:text-xl">
                    Android Mobile
                  </h2>
                  <p className="truncate text-xs text-text-muted">
                    Requires {androidAppSpecs.minAndroidVersion}
                  </p>
                </div>
              </div>
              <span className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-border bg-surface/80 px-2.5 py-1 text-[11px] font-medium text-text-secondary sm:gap-2 sm:px-3">
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" aria-hidden="true" />
                <span>5 steps</span>
              </span>
            </div>

            <ol className="mt-5 space-y-4 sm:mt-6 sm:space-y-5">
              {mobileSteps.map((item) => (
                <li key={item.step} className="flex items-start gap-3 sm:gap-4">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full border border-border bg-surface font-mono text-[11px] font-semibold text-text-primary sm:h-8 sm:w-8 sm:text-xs">
                    {item.step}
                  </span>
                  <div className="min-w-0 pt-0.5">
                    <h3 className="font-display text-sm font-semibold text-text-primary">
                      {item.title}
                    </h3>
                    <p className="mt-1 text-xs leading-relaxed text-text-secondary sm:text-sm">
                      {item.detail}
                    </p>
                  </div>
                </li>
              ))}
            </ol>

            <div className="mt-6 flex items-start gap-3 rounded-2xl border border-border bg-bg-secondary/80 p-3.5 text-xs leading-relaxed text-text-secondary sm:mt-7 sm:p-4">
              <ShieldCheck className="mt-0.5 h-4 w-4 shrink-0 text-text-primary" aria-hidden="true" />
              <p>
                Always keep Google Play Protect and built-in Android security protections active.
                Never disable device-wide security protections to install an APK.
              </p>
            </div>
          </section>

          <section id="tv" className="surface-panel rounded-3xl p-5 sm:p-8">
            <div className="flex items-center justify-between gap-2.5 border-b border-border pb-4 sm:pb-5">
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full border border-border bg-surface text-text-primary sm:h-11 sm:w-11">
                  <Tv className="h-5 w-5" aria-hidden="true" />
                </div>
                <div className="min-w-0">
                  <h2 className="truncate font-display text-base font-semibold text-text-primary sm:text-xl">
                    Android TV
                  </h2>
                  <p className="truncate text-xs text-text-muted">
                    Leanback &amp; 10-foot D-pad UI
                  </p>
                </div>
              </div>
              <span className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap rounded-full border border-border bg-surface/80 px-2.5 py-1 text-[11px] font-medium text-text-secondary sm:gap-2 sm:px-3">
                <span className="h-1.5 w-1.5 rounded-full bg-emerald-400" aria-hidden="true" />
                <span>3 steps</span>
              </span>
            </div>

            <p className="mt-4 text-xs leading-relaxed text-text-secondary sm:mt-5 sm:text-sm">
              {androidAppSpecs.tvSupport.explanation}
            </p>

            <ol className="mt-5 space-y-4 sm:mt-6 sm:space-y-5">
              {tvSteps.map((item) => (
                <li key={item.step} className="flex items-start gap-3 sm:gap-4">
                  <span className="flex h-7 w-7 shrink-0 items-center justify-center rounded-full border border-border bg-surface font-mono text-[11px] font-semibold text-text-primary sm:h-8 sm:w-8 sm:text-xs">
                    {item.step}
                  </span>
                  <div className="min-w-0 pt-0.5">
                    <h3 className="font-display text-sm font-semibold text-text-primary">
                      {item.title}
                    </h3>
                    <p className="mt-1 text-xs leading-relaxed text-text-secondary sm:text-sm">
                      {item.detail}
                    </p>
                  </div>
                </li>
              ))}
            </ol>

            <div className="mt-6 rounded-2xl border border-border bg-bg-secondary/80 p-3.5 sm:p-4">
              <div className="flex items-center gap-2 text-xs font-semibold text-text-primary">
                <Terminal className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
                <span>ADB Sideload Command</span>
              </div>
              <code className="mt-2 block overflow-x-auto whitespace-nowrap rounded-xl bg-surface px-3.5 py-2.5 font-mono text-xs text-text-primary">
                adb install -r SumanMovies-TV.apk
              </code>
            </div>
          </section>
        </div>

        <section className="surface-panel mt-6 rounded-3xl p-5 sm:mt-8 sm:p-8">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-border pb-4 sm:pb-5">
            <h2 className="flex items-center gap-2 font-display text-base font-semibold text-text-primary sm:gap-2.5 sm:text-lg">
              <AlertTriangle className="h-4 w-4 shrink-0 text-amber-400 sm:h-5 sm:w-5" aria-hidden="true" />
              <span>Troubleshooting</span>
            </h2>
            <Link
              href="/downloads"
              className="inline-flex shrink-0 items-center gap-1.5 whitespace-nowrap text-xs font-semibold text-text-primary hover:underline"
            >
              <span>Return to Downloads</span>
              <ArrowRight className="h-3.5 w-3.5" aria-hidden="true" />
            </Link>
          </div>

          <dl className="mt-5 grid grid-cols-1 gap-5 sm:mt-6 sm:gap-6 md:grid-cols-3">
            <div>
              <dt className="font-display text-sm font-semibold text-text-primary">
                App not installed / conflict
              </dt>
              <dd className="mt-1 text-xs leading-relaxed text-text-secondary sm:mt-1.5 sm:text-sm">
                If you previously installed a debug or differently signed build, uninstall the
                previous build first before installing an official signed release.
              </dd>
            </div>
            <div>
              <dt className="font-display text-sm font-semibold text-text-primary">
                Parsing package error
              </dt>
              <dd className="mt-1 text-xs leading-relaxed text-text-secondary sm:mt-1.5 sm:text-sm">
                Confirm your device runs Android 8.0 (API 26) or newer and re-download the APK to
                ensure the file is not incomplete.
              </dd>
            </div>
            <div>
              <dt className="font-display text-sm font-semibold text-text-primary">
                Insufficient storage
              </dt>
              <dd className="mt-1 text-xs leading-relaxed text-text-secondary sm:mt-1.5 sm:text-sm">
                Ensure enough free internal storage is available for the application package and
                offline downloaded media.
              </dd>
            </div>
          </dl>
        </section>
      </Container>
    </>
  );
}
