import { AlertCircle, CheckCircle2, Info } from 'lucide-react';
import { Button } from '../ui/button';
import { Card, CardContent } from '../ui/card';
import { cn } from '../../lib/utils';

export function StateMessage({ title, message, action, onAction, role = 'status', affectedRegion = 'content', tone = 'info' }) {
  const messageId = `${affectedRegion}-state-message`.replace(/[^a-z0-9-]/gi, '-');
  const Icon = role === 'alert' ? AlertCircle : tone === 'success' ? CheckCircle2 : Info;
  return (
    <Card role={role} aria-live="polite" aria-atomic="true" aria-label={affectedRegion} data-state-message={affectedRegion} className={cn('border-l-4', role === 'alert' ? 'border-l-[var(--color-negative)] bg-[var(--color-negative-background)]' : tone === 'success' ? 'border-l-[var(--color-positive)] bg-[var(--color-positive-background)]' : 'border-l-[var(--color-data-blue)]')}>
      <CardContent className="flex items-start gap-3">
        <Icon aria-hidden="true" className="mt-0.5 size-5 shrink-0 text-[var(--color-text-secondary)]" />
        <div className="min-w-0">
          <h2 className="text-base font-bold">{title}</h2>
          <p id={messageId} className="mt-1 text-sm text-[var(--color-text-secondary)]">{message}</p>
          {action && <Button type="button" variant="outline" size="sm" className="mt-4" onClick={onAction} aria-describedby={messageId}>{action}</Button>}
        </div>
      </CardContent>
    </Card>
  );
}
