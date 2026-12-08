import { useMemo } from 'react';
import { Chart as ChartJS, registerables } from 'chart.js';
import { Chart } from 'react-chartjs-2';
import { chartJsDefaults } from '@/design/chartTheme';
ChartJS.register(...registerables);
export function ChartJsChart({ type, data, options, ariaLabel = 'Chart' }) { const mergedOptions = useMemo(() => ({ ...chartJsDefaults, ...options, plugins: { ...chartJsDefaults.plugins, ...options?.plugins }, scales: { ...chartJsDefaults.scales, ...options?.scales } }), [options]); return <div role="img" aria-label={ariaLabel} className="relative h-full min-h-52 w-full"><Chart type={type} data={data} options={mergedOptions} /></div>; }
