import * as CheckboxPrimitive from '@radix-ui/react-checkbox';
import { Check } from 'lucide-react';
import { cn } from '@/lib/utils';
function Checkbox({ className, ...props }) { return <CheckboxPrimitive.Root data-slot="checkbox" className={cn('size-4 shrink-0 rounded-[var(--radius-sm)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] text-[var(--color-brand-white)] shadow-[var(--shadow-sm)] outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)] disabled:cursor-not-allowed disabled:opacity-50 data-[state=checked]:border-[var(--color-brand-solid-blue)] data-[state=checked]:bg-[var(--color-brand-solid-blue)]', className)} {...props}><CheckboxPrimitive.Indicator className="flex items-center justify-center"><Check className="size-3" /></CheckboxPrimitive.Indicator></CheckboxPrimitive.Root>; }
export { Checkbox };
