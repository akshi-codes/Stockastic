import { cn } from "@/lib/utils";
export function SkipToContent({
  targetId = "main-content",
  className,
  children = "Skip to main content",
}) {
  return (
    <a
      href={`#${targetId}`}
      className={cn(
        "sr-only fixed left-4 top-4 z-[100] rounded-[var(--radius-md)] bg-[var(--color-brand-solid-blue)] px-4 py-2 text-sm font-bold text-[var(--color-brand-white)] focus:not-sr-only focus:outline-none focus:ring-2 focus:ring-[var(--color-focus-ring)] focus:ring-offset-2",
        className,
      )}
    >
      {children}
    </a>
  );
}
