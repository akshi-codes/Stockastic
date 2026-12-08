import { cn } from '@/lib/utils';

export function AppShell({ sidebar, topbar, children, className }) {
  return (
    <div className={cn('min-h-screen bg-[var(--color-surface-subtle)] text-[var(--color-text-primary)]', className)}>
      {topbar}
      {sidebar ? (
        <div className="grid min-h-[calc(100vh-4rem)] md:grid-cols-[15rem_minmax(0,1fr)]">
          {sidebar}
          <main id="main-content" tabIndex="-1" className="min-w-0 focus:outline-none">
            {children}
          </main>
        </div>
      ) : (
        <main id="main-content" tabIndex="-1" className="focus:outline-none">{children}</main>
      )}
    </div>
  );
}
