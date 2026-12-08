import * as React from 'react';
import { cn } from '@/lib/utils';
const Textarea = React.forwardRef(function Textarea({ className, ...props }, ref) { return <textarea ref={ref} data-slot="textarea" className={cn('min-h-24 w-full rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] px-3 py-2 text-sm text-[var(--color-text-primary)] shadow-[var(--shadow-sm)] outline-none placeholder:text-[var(--color-text-muted)] focus:border-[var(--color-focus-ring)] disabled:cursor-not-allowed disabled:opacity-50', className)} {...props} />; });
export { Textarea };
