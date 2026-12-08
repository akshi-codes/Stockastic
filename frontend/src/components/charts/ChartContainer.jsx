import { cn } from '@/lib/utils';
export function ChartContainer({ children, className, height = 320, label = 'Chart' }) { return <div role="img" aria-label={label} className={cn('relative w-full rounded-[var(--radius-lg)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] p-4', className)} style={{ minHeight: height }}>{children}</div>; }
