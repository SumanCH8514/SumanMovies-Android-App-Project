export interface NavLinkItem {
  label: string;
  href: string;
}

export const headerNavLinks: NavLinkItem[] = [
  { label: "Features", href: "/features" },
  { label: "Screenshots", href: "/screenshots" },
  { label: "Downloads", href: "/downloads" },
  { label: "Changelog", href: "/changelog" },
  { label: "FAQ", href: "/faq" },
];

export const footerProductLinks: NavLinkItem[] = [
  { label: "Features", href: "/features" },
  { label: "Downloads", href: "/downloads" },
  { label: "Screenshots", href: "/screenshots" },
  { label: "Changelog", href: "/changelog" },
];

export const footerResourceLinks: NavLinkItem[] = [
  { label: "User Guide", href: "/guide" },
  { label: "Installation guide", href: "/installation" },
  { label: "FAQ", href: "/faq" },
  { label: "About", href: "/about" },
  { label: "Support", href: "/support" },
];

export const footerLegalLinks: NavLinkItem[] = [
  { label: "Privacy Policy", href: "/privacy-policy" },
  { label: "Terms and Conditions", href: "/terms" },
  { label: "Disclaimer", href: "/disclaimer" },
];
