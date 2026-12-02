"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import Image from "next/image";
import { usePathname } from "next/navigation";
import { AnimatePresence, motion } from "framer-motion";
import { Download, Github, Menu, X } from "lucide-react";
import { headerNavLinks } from "@/config/navigation";
import { siteConfig } from "@/config/site";
import { Container } from "@/components/ui/Container";
import { ThemeSwitcher } from "@/components/theme/ThemeSwitcher";
import { cn, withBasePath } from "@/lib/utils";

export function SiteHeader() {
  const pathname = usePathname();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    setMobileMenuOpen(false);
  }, [pathname]);

  useEffect(() => {
    if (!mobileMenuOpen) return;

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        setMobileMenuOpen(false);
        menuButtonRef.current?.focus();
      }
    };

    window.addEventListener("keydown", handleKeyDown);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [mobileMenuOpen]);

  return (
    <>
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-[8px] focus:bg-accent-button focus:px-4 focus:py-2.5 focus:text-sm focus:font-medium focus:text-white"
      >
        Skip to content
      </a>

      <header className="sticky top-0 z-40 border-b border-border bg-bg-primary/90 backdrop-blur-md transition-colors duration-150">
        <Container className="flex h-16 items-center justify-between gap-4">
          <Link
            href="/"
            className="flex min-h-[44px] items-center gap-2.5 rounded-[8px] pr-2 text-text-primary transition-opacity duration-150 hover:opacity-90"
          >
            <Image
              src={withBasePath("/branding/app-icon.png")}
              alt="SumanMovies logo"
              width={32}
              height={32}
              className="h-8 w-8 rounded-[8px] border border-border object-cover"
              priority
            />
            <span className="text-base font-semibold tracking-tight">{siteConfig.name}</span>
          </Link>

          <nav aria-label="Primary navigation" className="hidden items-center gap-1 lg:flex">
            {headerNavLinks.map((link) => {
              const isActive = pathname === link.href;
              return (
                <Link
                  key={link.href}
                  href={link.href}
                  className={cn(
                    "relative inline-flex min-h-[40px] items-center rounded-[8px] px-3.5 text-sm font-medium transition-colors duration-150",
                    isActive
                      ? "text-text-primary"
                      : "text-text-secondary hover:bg-surface/50 hover:text-text-primary"
                  )}
                >
                  {isActive && (
                    <motion.span
                      layoutId="header-active-nav"
                      transition={{ type: "spring", stiffness: 420, damping: 34 }}
                      className="absolute inset-0 -z-10 rounded-[8px] bg-surface"
                      aria-hidden="true"
                    />
                  )}
                  {link.label}
                </Link>
              );
            })}
          </nav>

          <div className="hidden items-center gap-2.5 lg:flex">
            <a
              href={siteConfig.githubRepoUrl}
              target="_blank"
              rel="noopener noreferrer"
              aria-label="View SumanMovies on GitHub"
              className="inline-flex h-10 w-10 items-center justify-center rounded-[10px] border border-border bg-bg-secondary text-text-secondary transition-colors duration-150 hover:bg-surface hover:text-text-primary"
            >
              <Github className="h-4 w-4" aria-hidden="true" />
            </a>

            <ThemeSwitcher />

            <Link
              href="/downloads"
              className="inline-flex h-10 items-center gap-2 rounded-[10px] bg-accent-button px-4 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
            >
              <Download className="h-4 w-4" aria-hidden="true" />
              <span>Download App</span>
            </Link>
          </div>

          <div className="flex items-center gap-2 lg:hidden">
            <ThemeSwitcher compact />
            <button
              ref={menuButtonRef}
              type="button"
              onClick={() => setMobileMenuOpen((prev) => !prev)}
              aria-expanded={mobileMenuOpen}
              aria-controls="mobile-navigation-drawer"
              aria-label={mobileMenuOpen ? "Close navigation menu" : "Open navigation menu"}
              className="inline-flex h-11 w-11 items-center justify-center rounded-[10px] border border-border bg-bg-secondary text-text-primary transition-colors duration-150 hover:bg-surface"
            >
              {mobileMenuOpen ? (
                <X className="h-5 w-5" aria-hidden="true" />
              ) : (
                <Menu className="h-5 w-5" aria-hidden="true" />
              )}
            </button>
          </div>
        </Container>
      </header>

      <AnimatePresence>
        {mobileMenuOpen && (
          <div className="fixed inset-0 z-50 lg:hidden" role="dialog" aria-modal="true" aria-label="Mobile navigation">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.18 }}
              className="fixed inset-0 bg-black/50 backdrop-blur-sm"
              onClick={() => setMobileMenuOpen(false)}
              aria-hidden="true"
            />
            <motion.nav
              id="mobile-navigation-drawer"
              aria-label="Mobile navigation links"
              initial={{ opacity: 0, y: -12 }}
              animate={{ opacity: 1, y: 0 }}
              exit={{ opacity: 0, y: -10 }}
              transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
              className="fixed inset-x-0 top-16 z-50 max-h-[calc(100dvh-4rem)] overflow-y-auto border-b border-border bg-bg-primary p-5 shadow-lg"
            >
            <div className="flex flex-col gap-1.5">
              {headerNavLinks.map((link) => {
                const isActive = pathname === link.href;
                return (
                  <Link
                    key={link.href}
                    href={link.href}
                    onClick={() => setMobileMenuOpen(false)}
                    className={cn(
                      "flex min-h-[44px] items-center rounded-[10px] px-4 text-base font-medium transition-colors duration-150",
                      isActive
                        ? "bg-surface text-text-primary"
                        : "text-text-secondary hover:bg-surface/60 hover:text-text-primary"
                    )}
                  >
                    {link.label}
                  </Link>
                );
              })}

              <Link
                href="/installation"
                onClick={() => setMobileMenuOpen(false)}
                className="flex min-h-[44px] items-center rounded-[10px] px-4 text-base font-medium text-text-secondary transition-colors duration-150 hover:bg-surface/60 hover:text-text-primary"
              >
                Installation Guide
              </Link>
              <Link
                href="/about"
                onClick={() => setMobileMenuOpen(false)}
                className="flex min-h-[44px] items-center rounded-[10px] px-4 text-base font-medium text-text-secondary transition-colors duration-150 hover:bg-surface/60 hover:text-text-primary"
              >
                About
              </Link>
              <Link
                href="/support"
                onClick={() => setMobileMenuOpen(false)}
                className="flex min-h-[44px] items-center rounded-[10px] px-4 text-base font-medium text-text-secondary transition-colors duration-150 hover:bg-surface/60 hover:text-text-primary"
              >
                Support
              </Link>
            </div>

            <div className="mt-5 flex flex-col gap-2.5 border-t border-border pt-5">
              <Link
                href="/downloads"
                onClick={() => setMobileMenuOpen(false)}
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] bg-accent-button px-4 text-sm font-semibold text-white transition-colors duration-150 hover:bg-accent-hover"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                <span>Download App</span>
              </Link>

              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-4 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
              >
                <Github className="h-4 w-4" aria-hidden="true" />
                <span>View on GitHub</span>
              </a>
            </div>
            </motion.nav>
          </div>
        )}
      </AnimatePresence>
    </>
  );
}
