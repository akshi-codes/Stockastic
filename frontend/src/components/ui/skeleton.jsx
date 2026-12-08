import { cn } from '@/lib/utils';
function Skeleton({ className, ...props }) { return <div data-slot="skeleton" className={cn('animate-pulse rounded-[var(--radius-md)] bg-[var(--color-solid-blue-10)]', className)} {...props} />; }
export { Skeleton };
