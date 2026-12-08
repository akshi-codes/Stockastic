import { cn } from '@/lib/utils';
export function PageContainer({ className, children, as: Element = 'div' }) { return <Element className={cn('mx-auto w-full max-w-7xl px-4 py-6 sm:px-6 lg:px-8', className)}>{children}</Element>; }
