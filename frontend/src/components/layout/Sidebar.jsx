import { cn } from '@/lib/utils';
export function Sidebar({ className, children, label = 'Sidebar' }) {
  return <aside aria-label={label} className={cn('border-b border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] px-4 py-3 md:min-h-full md:border-b-0 md:border-r md:px-3 md:py-6', className)}>{children}</aside>;
}
