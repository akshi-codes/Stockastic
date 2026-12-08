import { cn } from '@/lib/utils';
export function ChartLegend({ items, className }) { return <ul className={cn('flex flex-wrap gap-x-4 gap-y-2 text-xs text-[var(--color-text-secondary)]', className)}>{items.map(({ label, color }) => <li key={label} className="flex items-center gap-1.5"><span className="size-2 rounded-full" style={{ backgroundColor: color }} />{label}</li>)}</ul>; }
