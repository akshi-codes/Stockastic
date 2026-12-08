import * as React from 'react';
import { Button as ButtonPrimitive } from '@base-ui/react/button';
import { cva } from 'class-variance-authority';

import { cn } from '@/lib/utils';

const buttonVariants = cva(
  'inline-flex shrink-0 items-center justify-center gap-2 whitespace-nowrap rounded-[var(--radius-md)] border border-transparent text-sm font-bold leading-5 transition-colors outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)] focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50 [&>svg]:pointer-events-none [&>svg]:size-4 [&>svg]:shrink-0',
  {
    variants: {
      variant: {
        default:
          'bg-[var(--color-brand-solid-blue)] text-[var(--color-brand-white)] hover:bg-[var(--color-solid-blue-90)]',
        destructive:
          'bg-[var(--color-negative)] text-[var(--color-brand-white)] hover:bg-[var(--color-negative-dark)]',
        outline:
          'border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] text-[var(--color-text-primary)] hover:bg-[var(--color-surface-subtle)]',
        secondary:
          'bg-[var(--color-surface-subtle)] text-[var(--color-text-primary)] hover:bg-[var(--color-solid-blue-10)]',
        ghost:
          'text-[var(--color-text-primary)] hover:bg-[var(--color-surface-subtle)]',
        link: 'text-[var(--color-brand-solid-blue)] underline-offset-4 hover:underline',
      },
      size: {
        default: 'h-10 px-4 py-2',
        sm: 'h-9 rounded-[var(--radius-sm)] px-3',
        lg: 'h-11 rounded-[var(--radius-lg)] px-6',
        icon: 'size-10',
      },
    },
    defaultVariants: {
      variant: 'default',
      size: 'default',
    },
  },
);

const Button = React.forwardRef(function Button(
  { className, variant, size, render, ...props },
  ref,
) {
  return (
    <ButtonPrimitive
      ref={ref}
      data-slot="button"
      className={cn(buttonVariants({ variant, size }), className)}
      render={render}
      {...props}
    />
  );
});

export { Button, buttonVariants };
