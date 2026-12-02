"use client";

import { useEffect } from "react";
import Link from "next/link";
import { RefreshCw } from "lucide-react";
import { Container } from "@/components/ui/Container";

export default function GlobalError({
  error,
  reset,
}: {
  error: Error & { digest?: string };
  reset: () => void;
}) {
  useEffect(() => {
    console.error(error);
  }, [error]);

  return (
    <Container className="flex min-h-[65vh] flex-col items-center justify-center py-20 text-center">
      <p className="text-sm font-semibold uppercase tracking-wider text-accent">Error</p>
      <h1 className="mt-3 text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
        Something went wrong
      </h1>
      <p className="mt-3 max-w-md text-base text-text-secondary">
        An unexpected error occurred while loading this page. You can try again or return to the
        homepage.
      </p>
      <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
        <button
          type="button"
          onClick={() => reset()}
          className="inline-flex min-h-[48px] items-center gap-2 rounded-[10px] bg-accent-button px-5 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
        >
          <RefreshCw className="h-4 w-4" aria-hidden="true" />
          <span>Try again</span>
        </button>
        <Link
          href="/"
          className="inline-flex min-h-[48px] items-center rounded-[10px] border border-border bg-bg-secondary px-5 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
        >
          Back to Home
        </Link>
      </div>
    </Container>
  );
}
