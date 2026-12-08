import { Button } from './button';
import { cn } from '@/lib/utils';

export function IconButton({ label, className, children, ...props }) {
  return <Button aria-label={label} title={label} size="icon" className={cn('rounded-full', className)} {...props}>{children}</Button>;
}
