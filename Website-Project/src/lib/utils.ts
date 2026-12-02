export function cn(...inputs: Array<string | false | null | undefined>): string {
  return inputs.filter(Boolean).join(" ");
}

export function sanitizeMarkdownLines(markdown: string): string[] {
  return markdown
    .replace(/<[^>]*>/g, "")
    .split(/\r?\n/)
    .map((line) => line.trimEnd());
}

export function withBasePath(path: string): string {
  const basePath = (process.env.NEXT_PUBLIC_BASE_PATH || "").replace(/\/$/, "");
  if (!basePath) return path;
  const normalized = path.startsWith("/") ? path : `/${path}`;
  return `${basePath}${normalized}`;
}
