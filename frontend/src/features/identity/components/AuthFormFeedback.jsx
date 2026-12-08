import { forwardRef } from 'react';
import { CircleAlert, Info } from 'lucide-react';
import { cn } from '@/lib/utils';

export const authInputClass = 'mt-2 h-14 rounded-[var(--radius-lg)] px-6 text-base shadow-none transition-[border-color,box-shadow] duration-200 hover:border-[var(--color-solid-blue-30)] focus:border-[var(--color-brand-solid-blue)] focus-visible:ring-4 focus-visible:ring-[color-mix(in_srgb,var(--color-brand-solid-blue)_12%,transparent)] aria-invalid:border-[var(--color-negative)] aria-invalid:ring-1 aria-invalid:ring-[var(--color-negative)] aria-invalid:focus-visible:ring-4 aria-invalid:focus-visible:ring-[color-mix(in_srgb,var(--color-negative)_16%,transparent)]';

export const authSubmitClass = 'h-14 w-full rounded-[var(--radius-full)] bg-[var(--color-brand-red-orange)] text-base transition-[background-color,box-shadow,transform] duration-200 hover:bg-[var(--color-negative-dark)] hover:shadow-[0_10px_24px_-12px_rgb(255_86_64_/_.7)] active:translate-y-px disabled:opacity-60';

export function FieldMessage({ id, message, helper }) {
  return (
    <p id={id} data-field-message aria-live="polite" aria-atomic="true" className={cn('min-h-6 pt-1 text-xs font-medium leading-4 transition-colors duration-200', message ? 'text-[var(--color-negative)]' : 'text-[var(--color-text-muted)]')}>
      {message || helper || <span aria-hidden="true">&nbsp;</span>}
    </p>
  );
}

const tones = {
  error: {
    Icon: CircleAlert,
    box: 'border-[color-mix(in_srgb,var(--color-negative)_28%,transparent)] bg-[var(--color-negative-background)]',
    icon: 'text-[var(--color-negative)]',
  },
  notice: {
    Icon: Info,
    box: 'border-[color-mix(in_srgb,var(--color-warning)_35%,transparent)] bg-[var(--color-warning-background)]',
    icon: 'text-[var(--color-warning)]',
  },
};

export const FormAlert = forwardRef(function FormAlert({ id, message, tone = 'error', announcement, action, className }, ref) {
  const visible = Boolean(message);
  const { Icon, box, icon } = tones[tone] || tones.error;
  return (
    <div ref={ref} id={id} tabIndex={-1} data-form-alert className={cn('min-h-[4.5rem] py-1 outline-none', className)} aria-live="assertive" aria-atomic="true">
      {visible ? (
        <div className={cn('auth-form-alert flex items-start gap-3 rounded-[var(--radius-lg)] border px-4 py-2.5 text-sm leading-5 text-[var(--color-text-primary)]', box)}>
          <Icon aria-hidden="true" className={cn('mt-0.5 size-4 shrink-0', icon)} />
          <p className="min-w-0 flex-1 font-medium">{message}</p>
          {action}
        </div>
      ) : announcement ? <span className="sr-only">{announcement}</span> : null}
    </div>
  );
});

export const formAlertActionClass = '-my-0.5 inline-flex shrink-0 items-center gap-1 rounded-[var(--radius-sm)] px-1 py-0.5 text-sm font-bold text-[var(--color-text-primary)] underline decoration-[var(--color-brand-red-orange)] decoration-2 underline-offset-4 transition-colors hover:text-[var(--color-brand-red-orange)] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)] [&>svg]:size-3.5';

export function FormAlertAction({ onClick, children }) {
  return <button type="button" onClick={onClick} className={formAlertActionClass}>{children}</button>;
}
