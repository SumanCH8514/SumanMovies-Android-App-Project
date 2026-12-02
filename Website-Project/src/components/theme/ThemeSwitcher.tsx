"use client";

import { useEffect, useState } from "react";
import { useTheme } from "next-themes";
import { Monitor, Moon, Sun } from "lucide-react";
import { cn } from "@/lib/utils";

const themeOptions = [
  { value: "light", label: "Light mode", icon: Sun },
  { value: "dark", label: "Dark mode", icon: Moon },
  { value: "system", label: "System theme", icon: Monitor },
] as const;

export function ThemeSwitcher({ compact = false }: { compact?: boolean }) {
  const { theme, setTheme } = useTheme();
  const [mounted, setMounted] = useState(false);

  useEffect(() => {
    setMounted(true);
  }, []);

  if (!mounted) {
    return (
      <div
        className={cn(
          "inline-flex items-center rounded-[10px] border border-border bg-bg-secondary p-1",
          compact ? "h-10 w-[108px]" : "h-10 w-[114px]"
        )}
        aria-hidden="true"
      />
    );
  }

  const activeTheme = theme ?? "system";

  return (
    <div
      role="group"
      aria-label="Color theme"
      className="inline-flex items-center rounded-[10px] border border-border bg-bg-secondary p-1 transition-colors duration-150"
    >
      {themeOptions.map((option) => {
        const Icon = option.icon;
        const isActive = activeTheme === option.value;
        return (
          <button
            key={option.value}
            type="button"
            onClick={() => setTheme(option.value)}
            aria-label={option.label}
            aria-pressed={isActive}
            title={option.label}
            className={cn(
              "inline-flex min-h-[32px] min-w-[32px] items-center justify-center rounded-[7px] px-2 transition-colors duration-150",
              isActive
                ? "bg-surface-elevated text-text-primary shadow-sm ring-1 ring-border"
                : "text-text-muted hover:text-text-primary"
            )}
          >
            <Icon className="h-4 w-4" aria-hidden="true" />
          </button>
        );
      })}
    </div>
  );
}
