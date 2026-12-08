import { formatCompactNumber, formatCurrency, formatNumber, formatPercentage } from '@/lib/formatters';
const formatters = { number: formatNumber, currency: formatCurrency, percentage: formatPercentage, compact: formatCompactNumber };
export function NumberDisplay({ value, format = 'number', currency = 'INR', className, ...options }) { const formatter = formatters[format] || formatNumber; const display = format === 'currency' ? formatter(value, currency, options) : formatter(value, options); return <span className={className}>{display}</span>; }
