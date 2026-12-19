"use client";

import { useEffect, useRef, useState } from "react";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { AnimatePresence, motion } from "framer-motion";
import {
  BookOpen,
  ChevronRight,
  Download,
  Github,
  HelpCircle,
  History,
  Image as ImageIcon,
  Info,
  LifeBuoy,
  Menu,
  Sparkles,
  X,
  type LucideIcon,
} from "lucide-react";
import { headerNavLinks } from "@/config/navigation";
import { siteConfig } from "@/config/site";
import { Container } from "@/components/ui/Container";
import { ThemeSwitcher } from "@/components/theme/ThemeSwitcher";
import { cn } from "@/lib/utils";

const navIconMap: Record<string, LucideIcon> = {
  "/features": Sparkles,
  "/screenshots": ImageIcon,
  "/downloads": Download,
  "/changelog": History,
  "/faq": HelpCircle,
  "/installation": BookOpen,
  "/about": Info,
  "/support": LifeBuoy,
};

const secondaryNavLinks = [
  { href: "/installation", label: "Installation Guide" },
  { href: "/about", label: "About" },
  { href: "/support", label: "Support" },
];

export function SiteHeader() {
  const pathname = usePathname();
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [scrolled, setScrolled] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    const onScroll = () => setScrolled(window.scrollY > 12);
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();
    return () => window.removeEventListener("scroll", onScroll);
  }, []);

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

  const isGuideMobileHidden = pathname === "/guide";

  return (
    <>
      <a
        href="#main-content"
        className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-50 focus:rounded-[8px] focus:bg-accent-button focus:px-4 focus:py-2.5 focus:text-sm focus:font-medium focus:text-white"
      >
        Skip to content
      </a>

      <header
        className={cn(
          "sticky top-0 z-50 border-b transition-all duration-300",
          isGuideMobileHidden && "hidden lg:block",
          mobileMenuOpen
            ? "border-border bg-bg-primary"
            : scrolled
              ? "border-border bg-bg-primary/75 backdrop-blur-xl"
              : "border-transparent bg-bg-primary/60 backdrop-blur-md"
        )}
      >
        <Container className="flex h-16 items-center justify-between gap-4">
          <Link
            href="/"
            className="flex min-h-[44px] shrink-0 items-center gap-2.5 rounded-[8px] pr-2 text-text-primary transition-opacity duration-150 hover:opacity-90"
          >
            <svg
              viewBox="0 0 40 40"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
              aria-hidden="true"
              className="h-8 w-8 shrink-0 text-text-primary sm:h-9 sm:w-9"
            >
              <rect
                x="4"
                y="12"
                width="32"
                height="22"
                rx="4"
                stroke="currentColor"
                strokeWidth="2.2"
              />
              <path
                d="M4 13.5L34.5 6.5L36 12H4V13.5Z"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinejoin="round"
              />
              <path
                d="M11 12L14 7.5M19 12L22 7.5M27 12L30 7.5"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
              />
              <path
                d="M17 18.5L26 23.5L17 28.5V18.5Z"
                stroke="currentColor"
                strokeWidth="2.2"
                strokeLinejoin="round"
              />
            </svg>
            <div className="flex flex-col">
              <span className="font-display text-base font-bold leading-none tracking-tight text-text-primary sm:text-lg">
                {siteConfig.name}
              </span>
              <span className="mt-0.5 text-[10px] font-medium leading-none tracking-wide text-text-muted">
                a SumanOnline Project
              </span>
            </div>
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
              className="btn-pill-primary inline-flex h-10 shrink-0 items-center gap-2 whitespace-nowrap rounded-full px-5 text-sm font-semibold"
            >
              <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
              <span>Download APK</span>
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
          <div className="fixed inset-x-0 top-16 bottom-0 z-40 lg:hidden" role="dialog" aria-modal="true" aria-label="Mobile navigation">
            <motion.div
              initial={{ opacity: 0 }}
              animate={{ opacity: 1 }}
              exit={{ opacity: 0 }}
              transition={{ duration: 0.18 }}
              className="fixed inset-x-0 top-16 bottom-0 bg-black/50 backdrop-blur-sm"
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
              className="relative z-10 max-h-[calc(100dvh-4rem)] overflow-y-auto border-b border-border bg-bg-primary/95 p-4 shadow-xl backdrop-blur-md sm:p-5"
            >
            {[
              { title: "Explore", links: headerNavLinks },
              { title: "Resources", links: secondaryNavLinks },
            ].map((section, sectionIdx) => (
              <div key={section.title} className={sectionIdx > 0 ? "mt-4" : undefined}>
                <p className="mb-2 px-1 text-[11px] font-semibold uppercase tracking-[0.14em] text-text-muted">
                  {section.title}
                </p>
                <div className="flex flex-col gap-2">
                  {section.links.map((link) => {
                    const isActive = pathname === link.href;
                    const Icon = navIconMap[link.href] ?? Sparkles;
                    return (
                      <Link
                        key={link.href}
                        href={link.href}
                        onClick={() => setMobileMenuOpen(false)}
                        className={cn(
                          "group flex min-h-[48px] items-center justify-between rounded-xl border px-3 py-2 text-[15px] font-medium transition-all duration-150 active:scale-[0.99] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-accent/40",
                          isActive
                            ? "border-accent/50 bg-surface text-text-primary shadow-sm"
                            : "border-border/70 bg-bg-secondary/50 text-text-secondary hover:border-text-primary/35 hover:bg-surface hover:text-text-primary hover:shadow-sm"
                        )}
                      >
                        <span className="flex min-w-0 items-center gap-3">
                          <span
                            className={cn(
                              "inline-flex h-8 w-8 shrink-0 items-center justify-center rounded-lg border transition-colors duration-150",
                              isActive
                                ? "border-accent/40 bg-accent/10 text-accent"
                                : "border-border/70 bg-bg-primary/80 text-text-muted group-hover:border-text-primary/25 group-hover:text-text-primary"
                            )}
                          >
                            <Icon className="h-4 w-4" aria-hidden="true" />
                          </span>
                          <span className="truncate">{link.label}</span>
                        </span>
                        <ChevronRight
                          className={cn(
                            "h-4 w-4 shrink-0 transition-transform duration-150",
                            isActive
                              ? "text-accent"
                              : "text-text-muted/70 group-hover:translate-x-0.5 group-hover:text-text-primary"
                          )}
                          aria-hidden="true"
                        />
                      </Link>
                    );
                  })}
                </div>
              </div>
            ))}

            <div className="mt-5 flex flex-col gap-2.5 border-t border-border pt-4">
              <Link
                href="/downloads"
                onClick={() => setMobileMenuOpen(false)}
                className="btn-pill-primary inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-full px-4 text-sm font-semibold shadow-sm transition-transform duration-150 active:scale-[0.99]"
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                <span>Download APK</span>
              </Link>

              <a
                href={siteConfig.githubRepoUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex min-h-[48px] w-full items-center justify-center gap-2 rounded-xl border border-border bg-bg-secondary/70 px-4 text-sm font-medium text-text-primary transition-all duration-150 hover:border-text-primary/35 hover:bg-surface hover:shadow-sm active:scale-[0.99]"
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
