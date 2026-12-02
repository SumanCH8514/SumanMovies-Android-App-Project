import Link from "next/link";
import { ArrowLeft, Download } from "lucide-react";
import { Container } from "@/components/ui/Container";

export default function NotFound() {
  return (
    <Container className="flex min-h-[65vh] flex-col items-center justify-center py-20 text-center">
      <p className="text-sm font-semibold uppercase tracking-wider text-accent">404</p>
      <h1 className="mt-3 text-3xl font-bold tracking-tight text-text-primary sm:text-4xl">
        Page not found
      </h1>
      <p className="mt-3 max-w-md text-base text-text-secondary">
        The page you requested could not be found or has been moved.
      </p>
      <div className="mt-8 flex flex-wrap items-center justify-center gap-3">
        <Link
          href="/"
          className="inline-flex min-h-[48px] items-center gap-2 rounded-[10px] bg-accent-button px-5 text-sm font-medium text-white transition-colors duration-150 hover:bg-accent-hover"
        >
          <ArrowLeft className="h-4 w-4" aria-hidden="true" />
          <span>Back to Home</span>
        </Link>
        <Link
          href="/downloads"
          className="inline-flex min-h-[48px] items-center gap-2 rounded-[10px] border border-border bg-bg-secondary px-5 text-sm font-medium text-text-primary transition-colors duration-150 hover:bg-surface"
        >
          <Download className="h-4 w-4" aria-hidden="true" />
          <span>Downloads</span>
        </Link>
      </div>
    </Container>
  );
}
