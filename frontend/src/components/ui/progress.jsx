import * as ProgressPrimitive from '@radix-ui/react-progress';
import { cn, clamp } from '@/lib/utils';
function Progress({ className, value = 0, ...props }) { const safeValue = clamp(value, 0, 100); return <ProgressPrimitive.Root data-slot="progress" className={cn('relative h-2 w-full overflow-hidden rounded-full bg-[var(--color-solid-blue-10)]', className)} value={safeValue} {...props}><ProgressPrimitive.Indicator className="size-full flex-1 bg-[var(--color-brand-solid-blue)] transition-transform" style={{ transform: `translateX(-${100 - safeValue}%)` }} /></ProgressPrimitive.Root>; }
export { Progress };
