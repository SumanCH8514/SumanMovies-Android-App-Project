import { sanitizeMarkdownLines } from "@/lib/utils";

export function SafeMarkdown({ content }: { content: string }) {
  const lines = sanitizeMarkdownLines(content);

  return (
    <div className="space-y-3 text-sm leading-relaxed text-text-secondary">
      {lines.map((line, index) => {
        const trimmed = line.trim();
        if (!trimmed) return null;

        if (trimmed.startsWith("### ")) {
          return (
            <h4 key={index} className="pt-2 text-sm font-semibold text-text-primary">
              {trimmed.slice(4)}
            </h4>
          );
        }

        if (trimmed.startsWith("## ")) {
          return (
            <h3 key={index} className="pt-3 text-base font-semibold text-text-primary">
              {trimmed.slice(3)}
            </h3>
          );
        }

        if (trimmed.startsWith("# ")) {
          return (
            <h2 key={index} className="pt-3 text-lg font-semibold text-text-primary">
              {trimmed.slice(2)}
            </h2>
          );
        }

        if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
          return (
            <div key={index} className="flex items-start gap-2.5 pl-1">
              <span
                className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-accent"
                aria-hidden="true"
              />
              <span>{trimmed.slice(2)}</span>
            </div>
          );
        }

        return <p key={index}>{trimmed}</p>;
      })}
    </div>
  );
}
