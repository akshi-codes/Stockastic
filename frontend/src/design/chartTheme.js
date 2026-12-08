export const chartColors = Object.freeze(['var(--chart-1)', 'var(--chart-2)', 'var(--chart-3)', 'var(--chart-4)', 'var(--chart-5)']);

export const chartTheme = Object.freeze({
  colors: chartColors,
  grid: 'var(--color-border-subtle)',
  text: 'var(--color-text-secondary)',
  tooltip: { background: 'var(--color-surface-base)', border: 'var(--color-border-subtle)', text: 'var(--color-text-primary)' },
});

export const chartJsDefaults = Object.freeze({
  responsive: true,
  maintainAspectRatio: false,
  plugins: { legend: { labels: { color: chartTheme.text } } },
  scales: { x: { ticks: { color: chartTheme.text }, grid: { color: chartTheme.grid } }, y: { ticks: { color: chartTheme.text }, grid: { color: chartTheme.grid } } },
});
