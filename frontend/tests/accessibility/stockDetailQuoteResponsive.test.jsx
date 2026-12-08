import { readFileSync } from 'node:fs';
import { renderToStaticMarkup } from 'react-dom/server';
import { describe, expect, it } from 'vitest';
import { QuotePresentation } from '../../src/features/market/components/QuotePresentation';

const css = readFileSync(new URL('../../src/features/market/market.css', import.meta.url), 'utf8');

const cssBlock = (source, selector, startAt = 0) => {
  const selectorStart = source.indexOf(selector, startAt);
  const openBrace = source.indexOf('{', selectorStart);
  let depth = 0;
  for (let index = openBrace; index < source.length; index += 1) {
    if (source[index] === '{') depth += 1;
    if (source[index] === '}') depth -= 1;
    if (depth === 0) return source.slice(openBrace + 1, index);
  }
  throw new Error(`CSS block not found for ${selector}`);
};

const quote = {
  symbol: 'RELIANCE.NS',
  name: 'Reliance Industries',
  currency: 'INR',
  market: 'NSE',
  lastPrice: 1224.7,
  changeAmount: null,
  changePercent: null,
  providerTimestampUtc: '2026-09-07T03:50:00Z',
  freshness: 'STALE',
};

describe('MD-US-004 quote responsive degradation', () => {
  it('stacks the quote hero on narrow screens and keeps the layout shrinkable', () => {
    const mobileStart = css.indexOf('@media (max-width: 767px)');
    const page = cssBlock(css, '.stock-detail-page');
    const hero = cssBlock(css, '.detail-hero', mobileStart);
    const detailQuote = cssBlock(css, '.detail-quote', mobileStart);
    const html = renderToStaticMarkup(<main className="stock-detail-page"><QuotePresentation symbol="RELIANCE.NS" quote={quote} status="stale" /></main>);

    expect(page).toContain('min-width: 0');
    expect(mobileStart).toBeGreaterThan(-1);
    expect(hero).toContain('display: grid');
    expect(detailQuote).toContain('min-width: 0');
    expect(html).toContain('detail-hero');
    expect(html).toContain('detail-quote');
    expect(html).toContain('This quote is stale');
  });
});
