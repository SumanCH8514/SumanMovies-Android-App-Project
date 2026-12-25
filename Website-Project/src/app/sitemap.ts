import type { MetadataRoute } from "next";
import { siteConfig } from "@/config/site";

export const dynamic = "force-static";

const staticRoutes = [
  "/",
  "/features",
  "/downloads",
  "/screenshots",
  "/changelog",
  "/installation",
  "/faq",
  "/about",
  "/support",
  "/privacy-policy",
  "/bot-privacy",
  "/terms",
  "/disclaimer",
];

export default function sitemap(): MetadataRoute.Sitemap {
  const lastModified = new Date();
  return staticRoutes.map((route) => ({
    url: `${siteConfig.siteUrl}${route === "/" ? "" : route}`,
    lastModified,
    changeFrequency: route === "/" || route === "/downloads" || route === "/changelog" ? "daily" : "monthly",
    priority: route === "/" ? 1 : route === "/downloads" || route === "/features" ? 0.9 : 0.7,
  }));
}
