import { cn } from '@/lib/utils';
function Card({ className, ...props }) { return <section data-slot="card" className={cn('rounded-[var(--radius-lg)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] p-5 text-[var(--color-text-primary)] shadow-[var(--shadow-sm)]', className)} {...props} />; }
function CardHeader({ className, ...props }) { return <div data-slot="card-header" className={cn('mb-4 grid gap-1', className)} {...props} />; }
function CardTitle({ className, ...props }) { return <h3 data-slot="card-title" className={cn('text-lg font-bold', className)} {...props} />; }
function CardDescription({ className, ...props }) { return <p data-slot="card-description" className={cn('text-sm text-[var(--color-text-secondary)]', className)} {...props} />; }
function CardContent({ className, ...props }) { return <div data-slot="card-content" className={cn(className)} {...props} />; }
function CardFooter({ className, ...props }) { return <div data-slot="card-footer" className={cn('mt-4 flex items-center', className)} {...props} />; }
export { Card, CardHeader, CardTitle, CardDescription, CardContent, CardFooter };
