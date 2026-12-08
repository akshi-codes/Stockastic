import * as React from 'react';
import { cn } from '@/lib/utils';

const Input = React.forwardRef(function Input({ className, type = 'text', ...props }, ref) {
  return <input ref={ref} type={type} data-slot="input" className={cn('flex h-10 w-full rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] px-3 py-2 text-sm text-[var(--color-text-primary)] shadow-[var(--shadow-sm)] outline-none placeholder:text-[var(--color-text-muted)] focus:border-[var(--color-focus-ring)] disabled:cursor-not-allowed disabled:opacity-50', className)} {...props} />;
});
export { Input };
