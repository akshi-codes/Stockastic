import { renderToStaticMarkup } from 'react-dom/server';
import { describe, expect, it } from 'vitest';
import { OrderCard } from '../../src/features/market/components/OrderCard';
import { QuotePresentation } from '../../src/features/market/components/QuotePresentation';
import { isRetryableQuoteError, quoteViewState } from '../../src/features/market/state';

const quote = {
  symbol: 'RELIANCE.NS',
  name: 'Reliance Industries',
  currency: 'INR',
  market: 'NSE',
  lastPrice: 1224.7,
  changeAmount: 5.5,
  changePercent: 0.4511,
  open: 1220,
  high: 1228.4,
  low: 1217.8,
  previousClose: 1219.2,
  volume: 12904144,
  marketStatus: 'OPEN',
  providerTimestampUtc: '2026-09-07T03:50:00Z',
  freshness: 'LIVE',
};

const renderQuote = (props = {}) => renderToStaticMarkup(
  <QuotePresentation symbol="RELIANCE.NS" quote={quote} status="success" {...props} />,
);

describe('MD-US-004 selected-stock initial quote', () => {
  it('renders a successful snapshot with source time and optional quote fields', () => {
    const html = renderQuote();

    expect(html).toContain('Reliance Industries');
    expect(html).toContain('₹1,224.70');
    expect(html).toContain('Source time');
    expect(html).toContain('Open');
    expect(html).toContain('Previous close');
    expect(html).toContain('1,29,04,144');
    expect(html).toContain('Current snapshot');
    expect(html).toContain('Chart history unavailable');
    expect(html).toContain('single snapshot at the source time shown');
    expect(html).not.toContain('Streaming live prices');
  });

  it('uses market returned by the contract rather than deriving it from the symbol', () => {
    const html = renderQuote({ quote: { ...quote, market: 'BSE' } });
    expect(html).toContain('<span>BSE</span>');
  });

  it('renders loading and degraded snapshots without converting missing values to zero', () => {
    const loading = renderToStaticMarkup(<QuotePresentation symbol="RELIANCE.NS" />);
    const unavailable = renderQuote({
      status: 'unavailable',
      quote: { ...quote, freshness: 'UNAVAILABLE', lastPrice: null, changeAmount: null, providerTimestampUtc: null },
    });

    expect(loading).toContain('Loading the latest available quote');
    expect(unavailable).toContain('Quote unavailable');
    expect(unavailable).toContain('Price unavailable');
    expect(unavailable).toContain('Timestamp unavailable');
    expect(unavailable).not.toContain('₹0.00');
    expect(quoteViewState({ freshness: 'STALE' })).toBe('stale');
  });

  it('offers retry only for a retryable provider response', () => {
    const retryable = renderToStaticMarkup(<QuotePresentation symbol="RELIANCE.NS" status="unavailable" error={{ status: 503, retryable: true }} onRetry={() => {}} />);
    const permanent = renderToStaticMarkup(<QuotePresentation symbol="RELIANCE.NS" status="failure" error={{ status: 502, retryable: false }} onRetry={() => {}} />);

    expect(retryable).toContain('Retry quote request');
    expect(permanent).not.toContain('Retry quote request');
    expect(isRetryableQuoteError({ status: 429, retryable: true })).toBe(true);
    expect(isRetryableQuoteError({ status: 502, retryable: true })).toBe(false);
  });

  it('shows a right-side order preview without inventing protected amounts or submitting an order', () => {
    const withStockId = { ...quote, stockId: '00000000-0000-0000-0000-000000000001' };
    const signedOut = renderToStaticMarkup(<OrderCard quote={withStockId} />);
    const signedIn = renderToStaticMarkup(<OrderCard quote={withStockId} authenticated />);

    expect(signedOut).toContain('Order preview');
    expect(signedOut).toContain('Sign in to preview order');
    expect(signedOut).toContain('Latest quote');
    expect(signedOut).not.toContain('Available balance');
    expect(signedOut).not.toContain('Estimated amount');
    expect(signedIn).toContain('Preview buy order');
    expect(signedIn).toContain('Quantity');
    expect(signedIn).toContain('Market');
    expect(signedIn).toContain('Limit');
    expect(signedIn).not.toContain('Place order');
  });
});
