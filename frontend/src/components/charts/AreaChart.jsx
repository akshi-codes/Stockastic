import {
  Area,
  AreaChart as RechartsAreaChart,
  CartesianGrid,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import { chartColor } from "@/lib/chartUtils";
import { ChartTooltip } from "./ChartTooltip";
import { ResponsiveChart } from "./ResponsiveChart";
export function AreaChart({
  data,
  xKey,
  series,
  height,
  tooltipFormatter,
  ariaLabel = "Area chart",
}) {
  return (
    <div role="img" aria-label={ariaLabel}>
      <ResponsiveChart height={height}>
        <RechartsAreaChart data={data}>
          <CartesianGrid stroke="var(--color-border-subtle)" vertical={false} />
          <XAxis
            dataKey={xKey}
            tick={{ fill: "var(--color-text-secondary)", fontSize: 12 }}
            axisLine={false}
            tickLine={false}
          />
          <YAxis
            tick={{ fill: "var(--color-text-secondary)", fontSize: 12 }}
            axisLine={false}
            tickLine={false}
          />
          <Tooltip content={<ChartTooltip formatter={tooltipFormatter} />} />
          {series.map((item, index) => (
            <Area
              key={item.key}
              type="monotone"
              dataKey={item.key}
              name={item.name || item.key}
              stroke={item.color || chartColor(index)}
              fill={item.fill || item.color || chartColor(index)}
              fillOpacity={item.fillOpacity ?? 0.18}
              strokeWidth={2}
            />
          ))}
        </RechartsAreaChart>
      </ResponsiveChart>
    </div>
  );
}
