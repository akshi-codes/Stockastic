import { cn } from '@/lib/utils';
const spacing = { 1: 'gap-1', 2: 'gap-2', 3: 'gap-3', 4: 'gap-4', 6: 'gap-6', 8: 'gap-8' };
export function Stack({ className, gap = 4, children, ...props }) { return <div className={cn('flex flex-col', spacing[gap] || spacing[4], className)} {...props}>{children}</div>; }
