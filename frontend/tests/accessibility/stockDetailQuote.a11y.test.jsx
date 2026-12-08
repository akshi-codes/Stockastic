import { renderToStaticMarkup } from 'react-dom/server';
import { describe, expect, it } from 'vitest';
import { QuotePresentation } from '../../src/features/market/components/QuotePresentation';

const retryableError = { status: 503, retryable: true, code: 'PROVIDER_UNAVAILABLE' };

describe('MD-US-004 degraded quote accessibility', () => {
  it('uses one polite announcement region and textual non-color state cues', () => {
    const html = renderToStaticMarkup(<QuotePresentation symbol="RELIANCE.NS" status="unavailable" error={retryableError} onRetry={() => {}} />);

    expect((html.match(/aria-live="polite"/g) || [])).toHaveLength(1);
    expect((html.match(/role="status"/g) || [])).toHaveLength(1);
    expect(html).toContain('aria-atomic="true"');
    expect(html).toContain('Quote temporarily unavailable. Retry available.');
    expect(html).toContain('role="alert"');
    expect(html).toContain('Retry quote request');
  });

  it('exposes keyboard-operable controls and accessible unavailable text', () => {
    const html = renderToStaticMarkup(<QuotePresentation symbol="RELIANCE.NS" status="unavailable" error={retryableError} onRetry={() => {}} />);

    expect(html).toContain('<button type="button"');
    expect(html).toContain('Quote unavailable');
    expect(html).toContain('aria-live="polite"');
  });
});
