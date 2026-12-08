import * as TabsPrimitive from '@radix-ui/react-tabs';
import { cn } from '@/lib/utils';
const Tabs = TabsPrimitive.Root;
function TabsList({ className, ...props }) { return <TabsPrimitive.List data-slot="tabs-list" className={cn('inline-flex h-10 items-center gap-1 rounded-[var(--radius-md)] bg-[var(--color-solid-blue-10)] p-1', className)} {...props} />; }
function TabsTrigger({ className, ...props }) { return <TabsPrimitive.Trigger data-slot="tabs-trigger" className={cn('inline-flex h-8 items-center justify-center rounded-[var(--radius-sm)] px-3 text-sm font-bold text-[var(--color-text-secondary)] outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)] data-[state=active]:bg-[var(--color-surface-base)] data-[state=active]:text-[var(--color-text-primary)] data-[state=active]:shadow-[var(--shadow-sm)] disabled:pointer-events-none disabled:opacity-50', className)} {...props} />; }
function TabsContent({ className, ...props }) { return <TabsPrimitive.Content data-slot="tabs-content" className={cn('mt-3 outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)]', className)} {...props} />; }
export { Tabs, TabsList, TabsTrigger, TabsContent };
