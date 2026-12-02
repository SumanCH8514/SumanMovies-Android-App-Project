import Link from "next/link";
import Image from "next/image";
import {
  footerLegalLinks,
  footerProductLinks,
  footerResourceLinks,
} from "@/config/navigation";
import { siteConfig } from "@/config/site";
import { withBasePath } from "@/lib/utils";
import { Container } from "@/components/ui/Container";
import { ThemeSwitcher } from "@/components/theme/ThemeSwitcher";

export function SiteFooter() {
  const currentYear = new Date().getFullYear();

  return (
    <footer className="border-t border-border bg-bg-secondary transition-colors duration-150">
      <Container className="py-12 md:py-16">
        <div className="grid grid-cols-1 gap-10 sm:grid-cols-2 lg:grid-cols-4">
          <div className="space-y-4">
            <Link href="/" className="inline-flex items-center gap-2.5">
              <Image
                src={withBasePath("/branding/app-icon.png")}
                alt="SumanMovies logo"
                width={32}
                height={32}
                className="h-8 w-8 rounded-[8px] border border-border object-cover"
              />
              <span className="text-base font-semibold text-text-primary">
                {siteConfig.name}
              </span>
            </Link>
            <p className="text-sm leading-relaxed text-text-secondary">
              Free, ad-free Android media application built with Kotlin, Jetpack Compose, and
              Media3 ExoPlayer.
            </p>
            <p className="text-xs font-medium text-text-muted">
              <a
                href={siteConfig.brandUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="transition-colors duration-150 hover:text-text-primary"
              >
                {siteConfig.brandTagline}
              </a>
            </p>
          </div>

          <div>
            <h2 className="text-xs font-semibold uppercase tracking-wider text-text-muted">
              Product
            </h2>
            <ul className="mt-4 space-y-2.5">
              {footerProductLinks.map((link) => (
                <li key={link.href}>
                  <Link
                    href={link.href}
                    className="inline-flex min-h-[28px] items-center text-sm text-text-secondary transition-colors duration-150 hover:text-text-primary"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h2 className="text-xs font-semibold uppercase tracking-wider text-text-muted">
              Resources
            </h2>
            <ul className="mt-4 space-y-2.5">
              {footerResourceLinks.map((link) => (
                <li key={link.href}>
                  <Link
                    href={link.href}
                    className="inline-flex min-h-[28px] items-center text-sm text-text-secondary transition-colors duration-150 hover:text-text-primary"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
              <li>
                <a
                  href={siteConfig.githubRepoUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[28px] items-center text-sm text-text-secondary transition-colors duration-150 hover:text-text-primary"
                >
                  GitHub repository
                </a>
              </li>
              <li>
                <a
                  href={siteConfig.githubIssuesUrl}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex min-h-[28px] items-center text-sm text-text-secondary transition-colors duration-150 hover:text-text-primary"
                >
                  Report an issue
                </a>
              </li>
            </ul>
          </div>

          <div>
            <h2 className="text-xs font-semibold uppercase tracking-wider text-text-muted">
              Legal
            </h2>
            <ul className="mt-4 space-y-2.5">
              {footerLegalLinks.map((link) => (
                <li key={link.href}>
                  <Link
                    href={link.href}
                    className="inline-flex min-h-[28px] items-center text-sm text-text-secondary transition-colors duration-150 hover:text-text-primary"
                  >
                    {link.label}
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        </div>

        <div className="mt-10 flex flex-col items-start justify-between gap-4 border-t border-border pt-8 sm:flex-row sm:items-center">
          <p className="text-xs font-bold text-text-muted">
            &copy; {currentYear} {siteConfig.name}
          </p>
          <ThemeSwitcher compact />
        </div>
      </Container>
    </footer>
  );
}
