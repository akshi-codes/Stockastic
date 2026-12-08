import * as DialogPrimitive from '@radix-ui/react-dialog';
import { X } from 'lucide-react';
import { cn } from '@/lib/utils';
const Sheet = DialogPrimitive.Root;
const SheetTrigger = DialogPrimitive.Trigger;
const SheetClose = DialogPrimitive.Close;
function SheetContent({ side = 'right', className, children, ...props }) { const positions = { right: 'inset-y-0 right-0 h-full w-80 border-l', left: 'inset-y-0 left-0 h-full w-80 border-r', top: 'inset-x-0 top-0 w-full border-b', bottom: 'inset-x-0 bottom-0 w-full border-t' }; return <DialogPrimitive.Portal><DialogPrimitive.Overlay className="fixed inset-0 z-50 bg-[rgb(25_43_55_/_0.52)]" /><DialogPrimitive.Content data-slot="sheet-content" className={cn('fixed z-50 grid gap-4 overflow-auto border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] p-6 text-[var(--color-text-primary)] shadow-[var(--shadow-lg)] outline-none', positions[side], className)} {...props}>{children}<DialogPrimitive.Close className="absolute right-4 top-4 rounded-[var(--radius-sm)] text-[var(--color-text-secondary)] focus:outline-none focus:ring-2 focus:ring-[var(--color-focus-ring)]"><X className="size-4" /><span className="sr-only">Close</span></DialogPrimitive.Close></DialogPrimitive.Content></DialogPrimitive.Portal>; }
const SheetHeader = ({ className, ...props }) => <div className={cn('grid gap-1.5', className)} {...props} />;
const SheetFooter = ({ className, ...props }) => <div className={cn('mt-auto flex flex-col gap-2', className)} {...props} />;
const SheetTitle = ({ className, ...props }) => <DialogPrimitive.Title className={cn('text-lg font-bold', className)} {...props} />;
const SheetDescription = ({ className, ...props }) => <DialogPrimitive.Description className={cn('text-sm text-[var(--color-text-secondary)]', className)} {...props} />;
export { Sheet, SheetTrigger, SheetClose, SheetContent, SheetHeader, SheetFooter, SheetTitle, SheetDescription };
