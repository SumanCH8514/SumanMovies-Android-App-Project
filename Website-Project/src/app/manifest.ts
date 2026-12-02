import type { MetadataRoute } from "next";
import { siteConfig } from "@/config/site";
import { withBasePath } from "@/lib/utils";

export const dynamic = "force-static";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: siteConfig.name,
    short_name: siteConfig.name,
    description: siteConfig.description,
    start_url: withBasePath("/"),
    display: "standalone",
    background_color: "#0B0D12",
    theme_color: "#7C3AED",
    icons: [
      {
        src: withBasePath("/icons/icon-512.png"),
        sizes: "512x512",
        type: "image/png",
      },
    ],
  };
}
