import { cn } from '@/lib/utils';

export function FormError({ id, message, className }) {
  return message ? <p id={id} role="alert" aria-live="assertive" className={cn('text-sm font-medium text-[var(--color-negative)]', className)}>{message}</p> : null;
}
