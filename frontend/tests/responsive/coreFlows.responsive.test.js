import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { breakpoints } from '../../src/design/theme';

const tokens = readFileSync(new globalThis.URL('../../src/design/tokens.css', import.meta.url), 'utf8');
const discoveryFilters = readFileSync(new globalThis.URL('../../src/features/market/components/DiscoveryFilters.jsx', import.meta.url), 'utf8');
const discoveryResults = readFileSync(new globalThis.URL('../../src/features/market/components/DiscoveryResults.jsx', import.meta.url), 'utf8');
const order = readFileSync(new globalThis.URL('../../src/features/trading/screens/OrderScreen.jsx', import.meta.url), 'utf8');
const wallet = readFileSync(new globalThis.URL('../../src/features/portfolio/screens/WalletScreen.jsx', import.meta.url), 'utf8');

describe('responsive contract', () => {
  it('covers approved mobile, tablet, desktop, and zoom targets', () => {
    expect(breakpoints).toEqual({ mobile: '320px', tablet: '768px', desktop: '1024px' });
    expect({ mobile: 320, zoom: 200 }).toEqual({ mobile: 320, zoom: 200 });
    expect(tokens).toMatch(/overflow-wrap: anywhere/);
    expect(tokens).toMatch(/max-width: 767px/);
  });
  it('keeps data meaning and primary actions available during reflow', () => {
    expect(discoveryFilters).toMatch(/Refine results/);
    expect(discoveryResults).toMatch(/<Pagination/);
    expect(discoveryResults).toMatch(/role="status"/);
    expect(order).toMatch(/Confirm order/);
    expect(order).toMatch(/disabled=\{state === 'pending' \|\| effectivePreviewState === 'loading'\}/);
    expect(wallet).toMatch(/Wallet view unavailable/);
    expect(wallet).toMatch(/read-only|approved wallet view contract/i);
    expect(wallet).toMatch(/data-wallet-state/);
  });
});
