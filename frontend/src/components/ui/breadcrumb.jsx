import { ChevronRight, MoreHorizontal } from 'lucide-react';
import { cn } from '@/lib/utils';
function Breadcrumb({ ...props }) { return <nav aria-label="Breadcrumb" data-slot="breadcrumb" {...props} />; }
function BreadcrumbList({ className, ...props }) { return <ol className={cn('flex flex-wrap items-center gap-1.5 text-sm text-[var(--color-text-secondary)]', className)} {...props} />; }
function BreadcrumbItem({ className, ...props }) { return <li className={cn('inline-flex items-center gap-1.5', className)} {...props} />; }
function BreadcrumbLink({ className, ...props }) { return <a className={cn('transition-colors hover:text-[var(--color-text-primary)]', className)} {...props} />; }
function BreadcrumbPage({ className, ...props }) { return <span role="link" aria-disabled="true" aria-current="page" className={cn('font-bold text-[var(--color-text-primary)]', className)} {...props} />; }
const BreadcrumbSeparator = ({ children, className, ...props }) => <li role="presentation" aria-hidden="true" className={cn('[&>svg]:size-3.5', className)} {...props}>{children || <ChevronRight />}</li>;
const BreadcrumbEllipsis = ({ className, ...props }) => <span role="presentation" aria-hidden="true" className={cn('flex size-7 items-center justify-center', className)} {...props}><MoreHorizontal className="size-4" /><span className="sr-only">More</span></span>;
export { Breadcrumb, BreadcrumbList, BreadcrumbItem, BreadcrumbLink, BreadcrumbPage, BreadcrumbSeparator, BreadcrumbEllipsis };
