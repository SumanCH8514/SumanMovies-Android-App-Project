import type { Metadata } from "next";
import { siteConfig } from "@/config/site";
import { androidAppSpecs, faqItems } from "@/config/product";
import type { AppRelease } from "@/types";

export function createPageMetadata({
  title,
  description,
  path,
}: {
  title: string;
  description: string;
  path: string;
}): Metadata {
  const canonicalUrl = `${siteConfig.siteUrl}${path === "/" ? "" : path}`;
  const resolvedTitle = path === "/" ? title : `${title} — ${siteConfig.name}`;

  return {
    title: resolvedTitle,
    description,
    alternates: {
      canonical: canonicalUrl,
    },
    openGraph: {
      title: resolvedTitle,
      description,
      url: canonicalUrl,
      siteName: siteConfig.name,
      type: "website",
      images: [
        {
          url: `${siteConfig.siteUrl}/branding/app-icon.png`,
          width: 512,
          height: 512,
          alt: `${siteConfig.name} official icon`,
        },
      ],
    },
    twitter: {
      card: "summary_large_image",
      title: resolvedTitle,
      description,
      images: [`${siteConfig.siteUrl}/branding/app-icon.png`],
    },
  };
}

export function buildOrganizationJsonLd() {
  return {
    "@context": "https://schema.org",
    "@type": "Organization",
    name: siteConfig.brand,
    url: siteConfig.brandUrl,
    sameAs: [siteConfig.githubRepoUrl],
  };
}

export function buildWebsiteJsonLd() {
  return {
    "@context": "https://schema.org",
    "@type": "WebSite",
    name: siteConfig.name,
    url: siteConfig.siteUrl,
    publisher: {
      "@type": "Organization",
      name: siteConfig.brand,
      url: siteConfig.brandUrl,
    },
  };
}

export function buildSoftwareAppJsonLd(latestRelease: AppRelease | null) {
  return {
    "@context": "https://schema.org",
    "@type": "SoftwareApplication",
    name: siteConfig.name,
    operatingSystem: `Android ${androidAppSpecs.minAndroidVersion}`,
    applicationCategory: "MultimediaApplication",
    softwareVersion: latestRelease?.version ?? androidAppSpecs.repositoryVersionName,
    url: siteConfig.siteUrl,
    downloadUrl: latestRelease?.mobileAsset?.downloadUrl ?? siteConfig.githubReleasesUrl,
    author: {
      "@type": "Person",
      name: siteConfig.developer,
    },
    offers: {
      "@type": "Offer",
      price: "0",
      priceCurrency: "USD",
    },
  };
}

export function buildBreadcrumbJsonLd(items: Array<{ name: string; path: string }>) {
  return {
    "@context": "https://schema.org",
    "@type": "BreadcrumbList",
    itemListElement: items.map((item, idx) => ({
      "@type": "ListItem",
      position: idx + 1,
      name: item.name,
      item: `${siteConfig.siteUrl}${item.path === "/" ? "" : item.path}`,
    })),
  };
}

export function buildFaqJsonLd() {
  return {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: faqItems.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: item.answer,
      },
    })),
  };
}
