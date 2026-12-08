import { AreaChart } from '../../../components/charts/AreaChart';
import { NumberDisplay } from '../../../components/data-display/NumberDisplay';

const trend = [
  { day: 'Mon', value: 42 }, { day: 'Tue', value: 53 },
  { day: 'Wed', value: 48 }, { day: 'Thu', value: 68 },
  { day: 'Fri', value: 76 },
];
const watchlist = [
  ['RELIANCE', 'Reliance Industries', 1420.5, '+1.24%'],
  ['TCS', 'Tata Consultancy', 3120.4, '+0.82%'],
  ['HDFCBANK', 'HDFC Bank', 1680.3, '+0.42%'],
];

export function RepresentativePortfolio() {
  return <div className="landing-preview" aria-label="Representative portfolio dashboard preview">
    <div className="landing-preview-head landing-preview-stage"><div><span>Stockastic workspace</span><strong>Portfolio overview</strong></div><span className="landing-preview-badge">Sample view</span></div>
    <div className="landing-preview-body">
      <div className="landing-preview-balance landing-preview-stage">
        <span className="landing-preview-label">Total balance</span><strong><NumberDisplay value={24820} format="currency" /></strong><p>Illustrative portfolio value</p>
        <div className="landing-readiness"><span>Portfolio readiness</span><b>72%</b><div className="landing-readiness-track" role="img" aria-label="Representative readiness: 72 percent"><i /></div></div>
      </div>
      <div className="landing-preview-pulse landing-preview-stage">
        <div className="landing-preview-pulse-top"><div><span className="landing-preview-label">Market pulse</span><strong>NIFTY 50</strong></div><span>Normalized sample trend</span></div>
        <AreaChart data={trend} xKey="day" series={[{ key: 'value', name: 'Representative trend', color: 'var(--color-data-blue)', fill: 'var(--color-data-blue)' }]} height={120} ariaLabel="Illustrative normalized five-day NIFTY 50 trend" />
      </div>
      <div className="landing-preview-watchlist landing-preview-stage"><div className="landing-preview-listhead"><span className="landing-preview-label">Watchlist</span><span>Sample prices</span></div>
        <ul>{watchlist.map(([symbol, name, price, change]) => <li key={symbol}><div><strong>{symbol}</strong><small>{name}</small></div><span><NumberDisplay value={price} format="currency" /></span><em>{change}</em></li>)}</ul>
      </div>
    </div>
  </div>;
}
