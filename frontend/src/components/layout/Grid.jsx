import { cn } from '@/lib/utils';
const columns = { 1: 'grid-cols-1', 2: 'grid-cols-1 sm:grid-cols-2', 3: 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-3', 4: 'grid-cols-1 sm:grid-cols-2 lg:grid-cols-4' };
export function Grid({ className, columns: count = 2, children, ...props }) { return <div className={cn('grid gap-4', columns[count] || columns[2], className)} {...props}>{children}</div>; }
