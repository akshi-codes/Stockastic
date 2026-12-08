import * as DialogPrimitive from '@radix-ui/react-dialog';
import { X } from 'lucide-react';
import { cn } from '@/lib/utils';
const Dialog = DialogPrimitive.Root;
const DialogTrigger = DialogPrimitive.Trigger;
const DialogClose = DialogPrimitive.Close;
function DialogPortal({ ...props }) { return <DialogPrimitive.Portal data-slot="dialog-portal" {...props} />; }
function DialogOverlay({ className, ...props }) { return <DialogPrimitive.Overlay data-slot="dialog-overlay" className={cn('fixed inset-0 z-50 bg-[rgb(25_43_55_/_0.52)]', className)} {...props} />; }
function DialogContent({ className, children, showCloseButton = true, ...props }) { return <DialogPortal><DialogOverlay /><DialogPrimitive.Content data-slot="dialog-content" className={cn('fixed left-1/2 top-1/2 z-50 grid w-[calc(100%-2rem)] max-w-lg -translate-x-1/2 -translate-y-1/2 gap-4 rounded-[var(--radius-lg)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] p-6 text-[var(--color-text-primary)] shadow-[var(--shadow-lg)] outline-none', className)} {...props}>{children}{showCloseButton && <DialogPrimitive.Close className="absolute right-4 top-4 rounded-[var(--radius-sm)] text-[var(--color-text-secondary)] hover:text-[var(--color-text-primary)] focus:outline-none focus:ring-2 focus:ring-[var(--color-focus-ring)]"><X className="size-4" /><span className="sr-only">Close</span></DialogPrimitive.Close>}</DialogPrimitive.Content></DialogPortal>; }
function DialogHeader({ className, ...props }) { return <div className={cn('grid gap-1.5', className)} {...props} />; }
function DialogFooter({ className, ...props }) { return <div className={cn('flex flex-col-reverse gap-2 sm:flex-row sm:justify-end', className)} {...props} />; }
function DialogTitle({ className, ...props }) { return <DialogPrimitive.Title className={cn('text-lg font-bold', className)} {...props} />; }
function DialogDescription({ className, ...props }) { return <DialogPrimitive.Description className={cn('text-sm text-[var(--color-text-secondary)]', className)} {...props} />; }
export { Dialog, DialogTrigger, DialogClose, DialogContent, DialogHeader, DialogFooter, DialogTitle, DialogDescription };
