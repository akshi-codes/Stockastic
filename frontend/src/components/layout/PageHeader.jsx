import { cn } from '@/lib/utils';
export function PageHeader({ title, description, actions, className, children }) {
  return <header className={cn('mb-6 flex flex-col gap-4 border-b border-[var(--color-border-subtle)] pb-6 sm:flex-row sm:items-start sm:justify-between', className)}><div className="min-w-0"><h1 className="text-3xl font-bold tracking-tight text-[var(--color-text-primary)]">{title}</h1>{description && <p className="mt-2 max-w-2xl text-sm text-[var(--color-text-secondary)]">{description}</p>}{children}</div>{actions && <div className="flex shrink-0 flex-wrap gap-2">{actions}</div>}</header>;
}
