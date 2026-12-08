import { ArrowLeft, LockKeyhole, ShieldCheck } from 'lucide-react';
import { Link } from 'react-router-dom';
import { AsyncState } from '../../../components/feedback/AsyncState';
import { StatusIndicator } from '../../../components/data-display/StatusIndicator';
import { PageContainer } from '../../../components/layout/PageContainer';
import { PageHeader } from '../../../components/layout/PageHeader';
import { Stack } from '../../../components/layout/Stack';
import { Button, buttonVariants } from '../../../components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../../../components/ui/card';
import { isWalletReadContractApproved, isWalletViewState, walletStateLabel } from '../state';

export function WalletScreen({ state = 'loading', schemaApproved = isWalletReadContractApproved(), children, onRetry }) {
  /**
   * Render the contract-pending state before any request or field access. This
   * ensures an unapproved Portfolio schema cannot produce guessed wallet content
   * or accidentally expose a balance inferred by the client.
   */
  const resolvedState = isWalletViewState(state) ? state : 'failure';
  return (
    <PageContainer>
      <Stack gap={6}>
        <PageHeader title="Wallet" description="View your authoritative Portfolio wallet balance and account status." actions={<Link className={buttonVariants({ variant: 'outline', size: 'sm' })} to="/portfolio"><ArrowLeft aria-hidden="true" />Back to portfolio</Link>} />
        {!schemaApproved ? (
          <Card className="max-w-3xl" aria-labelledby="wallet-title" data-wallet-state="not-yet-loaded">
            <CardHeader><div className="mb-2 flex size-11 items-center justify-center rounded-full bg-[var(--color-warning-background)] text-[var(--color-warning)]"><LockKeyhole aria-hidden="true" /></div><CardTitle id="wallet-title">Wallet view unavailable</CardTitle><CardDescription>Portfolio has not published the approved versioned wallet read contract.</CardDescription></CardHeader>
            <CardContent className="space-y-4"><div className="rounded-[var(--radius-md)] border border-[var(--color-border-subtle)] bg-[var(--color-surface-subtle)] p-4"><StatusIndicator status="pending" label="Awaiting Portfolio contract approval" /><p className="mt-2 text-sm text-[var(--color-text-secondary)]">No wallet request was made, and no balance has been inferred or stored in the browser.</p></div><div className="flex items-start gap-3 text-sm text-[var(--color-text-secondary)]"><ShieldCheck className="mt-0.5 size-5 shrink-0 text-[var(--color-positive)]" aria-hidden="true" /><span>When enabled, this page will remain read-only and display only Portfolio-owned values and meanings.</span></div><Link className={buttonVariants({ size: 'sm' })} to="/portfolio">Return to portfolio</Link></CardContent>
          </Card>
        ) : (
          <AsyncState state={resolvedState} onRetry={onRetry} affectedRegion="wallet"><article aria-labelledby="wallet-title" aria-busy={state === 'loading'} data-wallet-state={resolvedState}><Card><CardHeader><CardTitle id="wallet-title">Wallet summary</CardTitle><CardDescription>Authoritative wallet information supplied by Portfolio.</CardDescription></CardHeader><CardContent><p role="status" aria-live="polite" className="mb-4 text-sm text-[var(--color-text-secondary)]">{resolvedState !== 'success' ? walletStateLabel(resolvedState) : 'Wallet information is current.'}</p>{typeof children === 'function' ? children() : children}</CardContent></Card></article></AsyncState>
        )}
        <Button variant="ghost" size="sm" className="w-fit" onClick={() => window.history.back()}>Use browser back</Button>
      </Stack>
    </PageContainer>
  );
}
