import { AlertCircle, CheckCircle2, Info, TriangleAlert } from 'lucide-react';
import { cn } from '@/lib/utils';
const icons = { default: Info, success: CheckCircle2, warning: TriangleAlert, destructive: AlertCircle };
function Alert({ className, variant = 'default', children, ...props }) { const Icon = icons[variant] || Info; const variants = { default: 'border-[var(--color-border-subtle)] bg-[var(--color-surface-base)]', success: 'border-[var(--color-positive)] bg-[var(--color-positive-background)]', warning: 'border-[var(--color-warning)] bg-[var(--color-warning-background)]', destructive: 'border-[var(--color-negative)] bg-[var(--color-negative-background)]' }; return <section role={variant === 'destructive' ? 'alert' : 'status'} data-slot="alert" className={cn('relative grid w-full grid-cols-[1rem_1fr] gap-x-3 rounded-[var(--radius-md)] border p-4 text-sm text-[var(--color-text-primary)]', variants[variant], className)} {...props}><Icon className="mt-0.5 size-4" />{children}</section>; }
const AlertTitle = ({ className, ...props }) => <h5 className={cn('mb-1 font-bold leading-none', className)} {...props} />;
const AlertDescription = ({ className, ...props }) => <div className={cn('text-[var(--color-text-secondary)] [&_p]:leading-relaxed', className)} {...props} />;
export { Alert, AlertTitle, AlertDescription };
