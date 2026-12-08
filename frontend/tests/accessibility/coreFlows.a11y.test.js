import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const source = (path) => readFileSync(new globalThis.URL(path, import.meta.url), 'utf8');
const tokens = source('../../src/design/tokens.css');
const stateMessage = source('../../src/components/feedback/StateMessage.jsx');
const formError = source('../../src/components/accessibility/FormError.jsx');
const kyc = source('../../src/features/identity/screens/KycScreen.jsx');
const stockDetail = source('../../src/features/market/screens/StockDetailScreen.jsx');
const quotePresentation = source('../../src/features/market/components/QuotePresentation.jsx');
const wallet = source('../../src/features/portfolio/screens/WalletScreen.jsx');

describe('accessibility contract', () => {
  it('defines keyboard-visible focus, contrast roles, reduced motion, and responsive foundations', () => {
    expect(tokens).toMatch(/:focus-visible/);
    expect(tokens).toMatch(/--color-(text|muted|primary|danger|success)/);
    expect(tokens).toMatch(/prefers-reduced-motion/);
    expect(tokens).toMatch(/max-width: 767px/);
  });
  it('uses semantic status and alert announcements', () => {
    expect(stateMessage).toMatch(/role=\{role\}/);
    expect(stateMessage).toMatch(/aria-live="polite"/);
    expect(formError).toMatch(/role="alert"/);
    expect(formError).toMatch(/aria-live="assertive"/);
    expect(wallet).toMatch(/aria-labelledby="wallet-title"/);
    expect(wallet).toMatch(/aria-busy=\{state === 'loading'\}/);
    expect(wallet).toMatch(/role="status"/);
    expect(wallet).toMatch(/aria-live="polite"/);
    expect(wallet).toMatch(/data-wallet-state/);
    expect(stateMessage).toMatch(/aria-atomic="true"/);
  });
  it('associates field errors and provides an accessible quote-details alternative', () => {
    expect(kyc).toMatch(/aria-describedby/);
    expect(kyc).toMatch(/aria-invalid/);
    expect(quotePresentation).toMatch(/aria-label="Quote details"/);
    expect(stockDetail).toMatch(/aria-label/);
  });
});
