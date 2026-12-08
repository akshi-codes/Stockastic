import * as AvatarPrimitive from '@radix-ui/react-avatar';
import { cn } from '@/lib/utils';
function Avatar({ className, ...props }) { return <AvatarPrimitive.Root data-slot="avatar" className={cn('relative flex size-10 shrink-0 overflow-hidden rounded-full bg-[var(--color-solid-blue-10)]', className)} {...props} />; }
function AvatarImage({ className, ...props }) { return <AvatarPrimitive.Image data-slot="avatar-image" className={cn('aspect-square size-full object-cover', className)} {...props} />; }
function AvatarFallback({ className, ...props }) { return <AvatarPrimitive.Fallback data-slot="avatar-fallback" className={cn('flex size-full items-center justify-center text-sm font-bold text-[var(--color-text-primary)]', className)} {...props} />; }
export { Avatar, AvatarImage, AvatarFallback };
