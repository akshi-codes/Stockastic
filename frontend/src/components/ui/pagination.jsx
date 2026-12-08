import { ChevronLeft, ChevronRight, Ellipsis } from 'lucide-react';
import { cn } from '@/lib/utils';
function Pagination({ className, ...props }) { return <nav role="navigation" aria-label="Pagination" className={cn('mx-auto flex w-full justify-center', className)} {...props} />; }
const PaginationContent = ({ className, ...props }) => <ul className={cn('flex flex-row items-center gap-1', className)} {...props} />;
const PaginationItem = ({ ...props }) => <li {...props} />;
function PaginationLink({ className, isActive, size = 'icon', ...props }) { return <a aria-current={isActive ? 'page' : undefined} className={cn('inline-flex h-9 min-w-9 items-center justify-center rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] px-3 text-sm hover:bg-[var(--color-solid-blue-10)]', isActive && 'bg-[var(--color-brand-solid-blue)] text-[var(--color-brand-white)] hover:bg-[var(--color-solid-blue-90)]', size === 'default' && 'min-w-auto', className)} {...props} />; }
const PaginationPrevious = ({ className, ...props }) => <PaginationLink aria-label="Go to previous page" size="default" className={cn('gap-1 pl-2.5', className)} {...props}><ChevronLeft className="size-4" /><span>Previous</span></PaginationLink>;
const PaginationNext = ({ className, ...props }) => <PaginationLink aria-label="Go to next page" size="default" className={cn('gap-1 pr-2.5', className)} {...props}><span>Next</span><ChevronRight className="size-4" /></PaginationLink>;
const PaginationEllipsis = ({ className, ...props }) => <span aria-hidden="true" className={cn('flex h-9 w-9 items-center justify-center', className)} {...props}><Ellipsis className="size-4" /><span className="sr-only">More pages</span></span>;
export { Pagination, PaginationContent, PaginationItem, PaginationLink, PaginationPrevious, PaginationNext, PaginationEllipsis };
