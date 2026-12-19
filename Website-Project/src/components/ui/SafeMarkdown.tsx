import { Fragment, type ReactNode } from "react";
import { sanitizeMarkdownLines } from "@/lib/utils";

function sanitizeHref(rawUrl: string): string | null {
  const trimmed = rawUrl.trim();
  if (
    trimmed.startsWith("https://") ||
    trimmed.startsWith("http://") ||
    trimmed.startsWith("/")
  ) {
    return trimmed;
  }
  return null;
}

function renderInlineMarkdown(text: string): ReactNode[] {
  const tokenRegex = /(\*\*[^*]+\*\*|`[^`]+`|\[[^\]]+\]\([^)]+\))/g;
  const nodes: ReactNode[] = [];
  let lastIndex = 0;
  let match: RegExpExecArray | null;
  let keyIndex = 0;

  while ((match = tokenRegex.exec(text)) !== null) {
    if (match.index > lastIndex) {
      nodes.push(text.slice(lastIndex, match.index));
    }

    const token = match[0];
    if (token.startsWith("**") && token.endsWith("**")) {
      nodes.push(
        <strong key={keyIndex++} className="font-semibold text-text-primary">
          {token.slice(2, -2)}
        </strong>,
      );
    } else if (token.startsWith("`") && token.endsWith("`")) {
      nodes.push(
        <code
          key={keyIndex++}
          className="inline rounded-md border border-border/60 bg-surface px-1.5 py-0.5 font-mono text-[0.8em] text-text-primary [overflow-wrap:anywhere]"
        >
          {token.slice(1, -1)}
        </code>,
      );
    } else if (token.startsWith("[")) {
      const linkMatch = /^\[([^\]]+)\]\(([^)]+)\)$/.exec(token);
      if (linkMatch) {
        const [, label, rawHref] = linkMatch;
        const safeHref = sanitizeHref(rawHref);
        if (safeHref) {
          nodes.push(
            <a
              key={keyIndex++}
              href={safeHref}
              target={safeHref.startsWith("/") ? undefined : "_blank"}
              rel={safeHref.startsWith("/") ? undefined : "noopener noreferrer"}
              className="font-medium text-accent underline decoration-accent/50 underline-offset-2 [overflow-wrap:anywhere] transition-colors hover:decoration-accent"
            >
              {label}
            </a>,
          );
        } else {
          nodes.push(label);
        }
      } else {
        nodes.push(token);
      }
    }

    lastIndex = match.index + token.length;
  }

  if (lastIndex < text.length) {
    nodes.push(text.slice(lastIndex));
  }

  return nodes.map((node, i) => <Fragment key={i}>{node}</Fragment>);
}

export function SafeMarkdown({
  content,
  skipHeading,
}: {
  content: string;
  skipHeading?: string;
}) {
  const lines = sanitizeMarkdownLines(content);
  const normalizedSkip = skipHeading?.trim().toLowerCase();

  return (
    <div className="min-w-0 max-w-full space-y-2.5 text-sm leading-relaxed text-text-secondary [overflow-wrap:anywhere] sm:space-y-3">
      {lines.map((line, index) => {
        const trimmed = line.trim();
        if (!trimmed) return null;

        if (trimmed === "---" || trimmed === "***") {
          return <hr key={index} className="my-2 border-border/60" />;
        }

        if (trimmed.startsWith("### ")) {
          return (
            <h4
              key={index}
              className="pt-2 text-xs font-semibold uppercase tracking-wider text-text-primary sm:text-sm sm:normal-case sm:tracking-normal"
            >
              {renderInlineMarkdown(trimmed.slice(4))}
            </h4>
          );
        }

        if (trimmed.startsWith("## ")) {
          const headingText = trimmed.slice(3).trim();
          if (normalizedSkip && headingText.toLowerCase() === normalizedSkip) {
            return null;
          }
          return (
            <h3 key={index} className="pt-2.5 text-base font-semibold text-text-primary">
              {renderInlineMarkdown(headingText)}
            </h3>
          );
        }

        if (trimmed.startsWith("# ")) {
          const headingText = trimmed.slice(2).trim();
          if (normalizedSkip && headingText.toLowerCase() === normalizedSkip) {
            return null;
          }
          return (
            <h2 key={index} className="pt-2.5 text-lg font-semibold text-text-primary">
              {renderInlineMarkdown(headingText)}
            </h2>
          );
        }

        if (trimmed.startsWith("- ") || trimmed.startsWith("* ")) {
          return (
            <div key={index} className="flex min-w-0 items-start gap-2.5 pl-0.5 sm:pl-1">
              <span
                className="mt-2 h-1.5 w-1.5 shrink-0 rounded-full bg-accent"
                aria-hidden="true"
              />
              <span className="min-w-0 flex-1 [overflow-wrap:anywhere]">
                {renderInlineMarkdown(trimmed.slice(2))}
              </span>
            </div>
          );
        }

        return (
          <p key={index} className="min-w-0 [overflow-wrap:anywhere]">
            {renderInlineMarkdown(trimmed)}
          </p>
        );
      })}
    </div>
  );
}
