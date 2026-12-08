import * as TooltipPrimitive from '@radix-ui/react-tooltip';
import { cn } from '@/lib/utils';
const TooltipProvider = TooltipPrimitive.Provider;
const Tooltip = TooltipPrimitive.Root;
const TooltipTrigger = TooltipPrimitive.Trigger;
function TooltipContent({ className, sideOffset = 6, ...props }) { return <TooltipPrimitive.Portal><TooltipPrimitive.Content data-slot="tooltip-content" sideOffset={sideOffset} className={cn('z-50 overflow-hidden rounded-[var(--radius-sm)] bg-[var(--color-surface-inverse)] px-3 py-1.5 text-xs text-[var(--color-surface-base)] shadow-[var(--shadow-md)]', className)} {...props}><TooltipPrimitive.Arrow className="fill-[var(--color-surface-inverse)]" /></TooltipPrimitive.Content></TooltipPrimitive.Portal>; }
export { TooltipProvider, Tooltip, TooltipTrigger, TooltipContent };
