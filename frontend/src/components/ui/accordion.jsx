import * as AccordionPrimitive from '@radix-ui/react-accordion';
import { ChevronDown } from 'lucide-react';
import { cn } from '@/lib/utils';
const Accordion = AccordionPrimitive.Root;
function AccordionItem({ className, ...props }) { return <AccordionPrimitive.Item data-slot="accordion-item" className={cn('border-b border-[var(--color-border-subtle)]', className)} {...props} />; }
function AccordionTrigger({ className, children, ...props }) { return <AccordionPrimitive.Header className="flex"><AccordionPrimitive.Trigger data-slot="accordion-trigger" className={cn('flex flex-1 items-center justify-between py-4 text-left text-sm font-bold transition-all hover:text-[var(--color-brand-red-orange)] [&[data-state=open]>svg]:rotate-180', className)} {...props}>{children}<ChevronDown className="size-4 shrink-0 transition-transform" /></AccordionPrimitive.Trigger></AccordionPrimitive.Header>; }
function AccordionContent({ className, children, ...props }) { return <AccordionPrimitive.Content data-slot="accordion-content" className="overflow-hidden text-sm data-[state=closed]:animate-none"><div className={cn('pb-4 text-[var(--color-text-secondary)]', className)} {...props}>{children}</div></AccordionPrimitive.Content>; }
export { Accordion, AccordionItem, AccordionTrigger, AccordionContent };
