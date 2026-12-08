import { ArrowDownRight, ArrowUpRight, BriefcaseBusiness, ChevronRight, Clock3, Info, WalletCards } from 'lucide-react';
import { Link } from 'react-router-dom';

import { AreaChart } from '../../../components/charts/AreaChart';
import { ChartContainer } from '../../../components/charts/ChartContainer';
import { ChartLegend } from '../../../components/charts/ChartLegend';
import { DataTable } from '../../../components/data-display/DataTable';
import { NumberDisplay } from '../../../components/data-display/NumberDisplay';
import { StatusIndicator } from '../../../components/data-display/StatusIndicator';
import { AsyncState } from '../../../components/feedback/AsyncState';
import { Grid } from '../../../components/layout/Grid';
import { PageContainer } from '../../../components/layout/PageContainer';
import { PageHeader } from '../../../components/layout/PageHeader';
import { Stack } from '../../../components/layout/Stack';
import { Badge } from '../../../components/ui/badge';
import { Button, buttonVariants } from '../../../components/ui/button';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../../../components/ui/card';
import { cn } from '../../../lib/utils';

/**
 * Synthetic values used only to make the dashboard visually complete during
 * review. They are not an API contract, are not investor data, and must remain
 * local to presentation until an approved Portfolio read schema is available.
 */
export const PORTFOLIO_PRESENTATION_FIXTURE = {
  totalValue: 128460.75, availableCash: 18420.5, investedValue: 110040.25, dayChange: 1268.4, dayChangePercent: 0.99, overallChange: 18460.75, overallChangePercent: 16.78, updatedAt: 'Today, 16:42 IST',
  holdings: [
    { symbol: 'RELIANCE', name: 'Reliance Industries', units: 24, value: 34100.25, change: 2.14 },
    { symbol: 'TCS', name: 'Tata Consultancy Services', units: 12, value: 37444.8, change: 1.3 },
    { symbol: 'HDFCBANK', name: 'HDFC Bank', units: 18, value: 30245.4, change: 0.72 },
    { symbol: 'INFY', name: 'Infosys', units: 16, value: 18249.8, change: -0.81 },
  ],
  allocation: [{ label: 'Technology', value: 43, color: 'var(--color-data-blue)' }, { label: 'Financials', value: 28, color: 'var(--color-data-green)' }, { label: 'Energy', value: 18, color: 'var(--color-data-orange)' }, { label: 'Other', value: 11, color: 'var(--color-data-violet)' }],
  performance: [{ month: 'Apr', value: 96800 }, { month: 'May', value: 101200 }, { month: 'Jun', value: 99800 }, { month: 'Jul', value: 108600 }, { month: 'Aug', value: 119450 }, { month: 'Sep', value: 128460 }],
  activity: [{ label: 'Bought 4 RELIANCE shares', detail: 'Today, 14:18 IST', amount: -5680.0 }, { label: 'Dividend received · HDFCBANK', detail: 'Yesterday, 09:32 IST', amount: 486.2 }, { label: 'Bought 2 TCS shares', detail: '18 Sep 2026, 11:06 IST', amount: -6240.8 }],
};

function ChangeIndicator({ value, percent }) {
  const positive = value > 0; const zero = value === 0; const Icon = zero ? Info : positive ? ArrowUpRight : ArrowDownRight; const label = zero ? 'No change' : positive ? 'Gain' : 'Loss';
  return <span className={cn('inline-flex items-center gap-1 text-sm font-bold', zero ? 'text-[var(--color-text-secondary)]' : positive ? 'text-[var(--color-positive)]' : 'text-[var(--color-negative)]')}><Icon className="size-4" aria-hidden="true" /><span>{label}: {positive ? '+' : ''}<NumberDisplay value={value} format="currency" /> ({positive ? '+' : ''}{percent.toFixed(2)}%)</span></span>;
}

function MetricCard({ label, value, caption, children, emphasis = false }) {
  return <Card className={cn(emphasis && 'border-[var(--color-brand-solid-blue)] bg-[var(--color-brand-solid-blue)] text-[var(--color-brand-white)]')}><CardContent className="flex min-h-36 flex-col justify-between gap-5"><div className="flex items-start justify-between gap-3"><span className={cn('text-sm font-bold', emphasis ? 'text-[var(--color-solid-blue-20)]' : 'text-[var(--color-text-secondary)]')}>{label}</span>{children}</div><div><p className="font-mono text-2xl font-bold tracking-tight sm:text-3xl"><NumberDisplay value={value} format="currency" /></p>{caption && <p className={cn('mt-1 text-xs', emphasis ? 'text-[var(--color-solid-blue-20)]' : 'text-[var(--color-text-muted)]')}>{caption}</p>}</div></CardContent></Card>;
}

export function HoldingsScreen({ state = 'not-yet-loaded', holdings, snapshot, onRetry }) {
  /**
   * Prefer explicitly supplied holdings so tests and approved adapters can
   * replace the fixture without changing layout or table semantics.
   */
  const resolvedState = snapshot ? state : 'not-yet-loaded';
  const rows = holdings ?? snapshot?.holdings ?? [];
  const columns = [
    { id: 'holding', header: 'Holding', cell: (row) => <div><strong className="block">{row.symbol}</strong><span className="text-xs text-[var(--color-text-secondary)]">{row.name}</span></div> },
    { id: 'units', header: 'Units', cell: (row) => <span className="font-mono">{row.units}</span>, className: 'hidden sm:table-cell' },
    { id: 'value', header: 'Value', cell: (row) => <span className="font-mono font-bold"><NumberDisplay value={row.value} format="currency" /></span> },
    { id: 'change', header: 'Day change', cell: (row) => <ChangeIndicator value={row.value * row.change / 100} percent={row.change} /> },
  ];

  return <PageContainer><Stack gap={6}><PageHeader title="Portfolio" description="A clear view of your investments, available cash, and recent activity." actions={<><Button variant="outline" size="sm" onClick={() => window.location.reload()}><Clock3 aria-hidden="true" />Refresh view</Button><Link className={buttonVariants({ size: 'sm' })} to="/market/discovery">Explore investments</Link></>}><div className="mt-3 flex flex-wrap items-center gap-3 text-xs text-[var(--color-text-secondary)]"><StatusIndicator status={resolvedState === 'success' ? 'success' : 'pending'} label={resolvedState === 'success' ? `Updated ${snapshot.updatedAt}` : 'Portfolio data is not yet loaded'} /><span aria-hidden="true">•</span><span>Values are indicative and read-only in this view.</span></div></PageHeader><AsyncState state={resolvedState} onRetry={onRetry} affectedRegion="portfolio dashboard">{() => <Stack gap={6}>
    <section aria-labelledby="portfolio-summary-title"><div className="mb-3 flex items-center justify-between gap-3"><div><h2 id="portfolio-summary-title" className="text-lg font-bold">At a glance</h2><p className="text-sm text-[var(--color-text-secondary)]">Your portfolio value across current positions and cash.</p></div><Badge variant="secondary">INR</Badge></div><Grid columns={4}><MetricCard label="Total portfolio value" value={snapshot.totalValue} caption="Current estimated value" emphasis><BriefcaseBusiness className="size-5 text-[var(--color-brand-red-orange)]" aria-hidden="true" /></MetricCard><MetricCard label="Available cash" value={snapshot.availableCash} caption="Ready to invest"><WalletCards className="size-5 text-[var(--color-data-blue)]" aria-hidden="true" /></MetricCard><MetricCard label="Invested value" value={snapshot.investedValue} caption="Across 4 holdings"><BriefcaseBusiness className="size-5 text-[var(--color-data-green)]" aria-hidden="true" /></MetricCard><Card><CardContent className="flex min-h-36 flex-col justify-between gap-5"><div className="flex items-start justify-between"><span className="text-sm font-bold text-[var(--color-text-secondary)]">Today's change</span><ArrowUpRight className="size-5 text-[var(--color-positive)]" aria-hidden="true" /></div><div><p className="font-mono text-2xl font-bold tracking-tight text-[var(--color-positive)]">+<NumberDisplay value={snapshot.dayChange} format="currency" /></p><ChangeIndicator value={snapshot.dayChange} percent={snapshot.dayChangePercent} /></div></CardContent></Card></Grid></section>
    <Grid columns={2}><Card><CardHeader><CardTitle>Portfolio performance</CardTitle><CardDescription>Estimated total value over the last six months.</CardDescription></CardHeader><CardContent><ChartContainer height={260} label="Portfolio value area chart"><AreaChart data={snapshot.performance} xKey="month" series={[{ key: 'value', name: 'Portfolio value', color: 'var(--color-data-blue)' }]} height={220} tooltipFormatter={(value) => <NumberDisplay value={value} format="currency" />} ariaLabel="Portfolio value trend from April through September" /></ChartContainer><div className="mt-4 flex items-center justify-between gap-3"><ChangeIndicator value={snapshot.overallChange} percent={snapshot.overallChangePercent} /><span className="text-xs text-[var(--color-text-muted)]">Since Apr 2026</span></div></CardContent></Card><Card><CardHeader><CardTitle>Allocation</CardTitle><CardDescription>How your invested value is distributed.</CardDescription></CardHeader><CardContent><div className="space-y-4" aria-label="Portfolio allocation breakdown">{snapshot.allocation.map((item) => <div key={item.label}><div className="mb-1 flex justify-between gap-3 text-sm"><span className="flex items-center gap-2"><span className="size-2.5 rounded-full" style={{ backgroundColor: item.color }} aria-hidden="true" />{item.label}</span><strong>{item.value}%</strong></div><div className="h-2 overflow-hidden rounded-full bg-[var(--color-solid-blue-10)]"><div className="h-full rounded-full" style={{ width: `${item.value}%`, backgroundColor: item.color }} /></div></div>)}</div><ChartLegend className="mt-6" items={snapshot.allocation.map(({ label, color }) => ({ label, color }))} /></CardContent></Card></Grid>
    <section aria-labelledby="holdings-title"><Card><CardHeader className="flex flex-row items-start justify-between gap-3"><div><CardTitle id="holdings-title">Holdings</CardTitle><CardDescription>Your current positions, sorted by portfolio value.</CardDescription></div><Link className="inline-flex items-center gap-1 text-sm font-bold text-[var(--color-brand-solid-blue)] hover:underline" to="/portfolio/holdings">View all <ChevronRight className="size-4" aria-hidden="true" /></Link></CardHeader><CardContent><DataTable columns={columns} rows={rows} caption="Current portfolio holdings" emptyTitle="No holdings yet" emptyDescription="Your holdings will appear here once an approved portfolio position is available." /></CardContent></Card></section>
    <Grid columns={2}><Card><CardHeader><CardTitle>Wallet & account</CardTitle><CardDescription>Review cash availability and account status.</CardDescription></CardHeader><CardContent><div className="flex items-start gap-3 rounded-[var(--radius-md)] bg-[var(--color-surface-subtle)] p-4"><StatusIndicator status="pending" /><div className="min-w-0"><p className="font-bold">Wallet view is pending contract approval</p><p className="mt-1 text-sm text-[var(--color-text-secondary)]">The read-only Portfolio wallet contract is not enabled yet. No wallet request was made.</p></div></div><Link className={cn(buttonVariants({ variant: 'outline', size: 'sm' }), 'mt-4')} to="/portfolio/wallet">Open wallet status <ChevronRight aria-hidden="true" /></Link></CardContent></Card><Card><CardHeader><CardTitle>Recent activity</CardTitle><CardDescription>Latest approved portfolio events.</CardDescription></CardHeader><CardContent><ul className="divide-y divide-[var(--color-border-subtle)]" aria-label="Recent portfolio activity">{snapshot.activity.map((event) => <li key={`${event.label}-${event.detail}`} className="flex items-center justify-between gap-4 py-3 first:pt-0 last:pb-0"><div className="min-w-0"><p className="truncate text-sm font-bold">{event.label}</p><p className="mt-1 text-xs text-[var(--color-text-muted)]">{event.detail}</p></div><span className={cn('shrink-0 font-mono text-sm font-bold', event.amount > 0 ? 'text-[var(--color-positive)]' : 'text-[var(--color-text-primary)]')}>{event.amount > 0 ? '+' : ''}<NumberDisplay value={event.amount} format="currency" /></span></li>)}</ul></CardContent></Card></Grid>
  </Stack>}</AsyncState></Stack></PageContainer>;
}
