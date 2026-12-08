import { chartColors } from '@/design/chartTheme';

export const chartColor = (index = 0) => chartColors[index % chartColors.length];
export const toChartSeries = (records, xKey, yKey) => records.map((record) => ({ x: record[xKey], y: record[yKey] }));
export const hasChartData = (data) => Array.isArray(data) && data.length > 0;
