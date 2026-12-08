import { LoaderCircle } from 'lucide-react';
import { cn } from '@/lib/utils';
export function LoadingOverlay({ label = 'Loading', className }) { return <div role="status" aria-live="polite" aria-label={label} className={cn('absolute inset-0 z-20 flex items-center justify-center rounded-[inherit] bg-[var(--color-overlay)] backdrop-blur-[1px]', className)}><LoaderCircle className="size-6 animate-spin text-[var(--color-brand-solid-blue)]" /><span className="sr-only">{label}</span></div>; }
