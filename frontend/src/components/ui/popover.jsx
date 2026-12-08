import * as PopoverPrimitive from '@radix-ui/react-popover';
import { cn } from '@/lib/utils';
const Popover = PopoverPrimitive.Root;
const PopoverTrigger = PopoverPrimitive.Trigger;
const PopoverAnchor = PopoverPrimitive.Anchor;
function PopoverContent({ className, align = 'center', sideOffset = 8, ...props }) { return <PopoverPrimitive.Portal><PopoverPrimitive.Content data-slot="popover-content" align={align} sideOffset={sideOffset} className={cn('z-50 w-72 rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] p-4 text-[var(--color-text-primary)] shadow-[var(--shadow-md)] outline-none', className)} {...props} /></PopoverPrimitive.Portal>; }
export { Popover, PopoverTrigger, PopoverAnchor, PopoverContent };
