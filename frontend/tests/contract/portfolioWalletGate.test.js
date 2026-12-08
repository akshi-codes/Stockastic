import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';
import { portfolioApi } from '../../src/features/portfolio/api';
import {
  isWalletReadContractApproved,
  PORTFOLIO_WALLET_READ_CONTRACT_APPROVED,
} from '../../src/features/portfolio/state';

const adapterSource = readFileSync(new globalThis.URL('../../src/features/portfolio/api.js', import.meta.url), 'utf8');
const holdingsSource = readFileSync(new globalThis.URL('../../src/features/portfolio/screens/HoldingsScreen.jsx', import.meta.url), 'utf8');
const routerSource = readFileSync(new globalThis.URL('../../src/routes/AppRouter.jsx', import.meta.url), 'utf8');
const portfolioRoutesSource = readFileSync(new globalThis.URL('../../src/features/portfolio/routes.jsx', import.meta.url), 'utf8');

describe('Portfolio wallet contract gate', () => {
  it('keeps the wallet read contract disabled until Portfolio approval', () => {
    expect(PORTFOLIO_WALLET_READ_CONTRACT_APPROVED).toBe(false);
    expect(isWalletReadContractApproved()).toBe(false);
  });

  it('does not issue a Gateway request while the response schema is gated', async () => {
    await expect(portfolioApi.wallet()).rejects.toMatchObject({
      category: 'unavailable',
    });
  });

  it('does not define the internal account-wallet route in the frontend adapter', async () => {
    await expect(portfolioApi.wallet()).rejects.not.toMatchObject({
      url: '/internal/v1/portfolio/account-wallet',
    });
    expect(adapterSource).not.toContain('/internal/v1/portfolio/account-wallet');
    expect(adapterSource).toContain("'/api/v1/portfolio/wallet'");
  });

  it('does not enable a guessed wallet schema or browser mutation', () => {
    expect(adapterSource).not.toMatch(/POST|PUT|PATCH|DELETE/);
    expect(adapterSource).not.toMatch(/accountId|walletId|availableBalance|lockedBalance/);
  });

  it('does not render presentation fixtures on the production portfolio route', () => {
    expect(holdingsSource).toContain("state = 'not-yet-loaded'");
    expect(holdingsSource).toContain('const resolvedState = snapshot ? state : \'not-yet-loaded\'');
    expect(holdingsSource).toContain('const rows = holdings ?? snapshot?.holdings ?? []');
    expect(portfolioRoutesSource).toContain("element: <HoldingsScreen />");
    expect(routerSource).toContain('snapshot={PORTFOLIO_PRESENTATION_FIXTURE}');
  });

  it('keeps the development preview behind the authenticated route guard', () => {
    expect(routerSource.indexOf('{devPortfolioPreview}')).toBeGreaterThan(routerSource.indexOf('<Route element={<ProtectedRoute />}>'));
    expect(routerSource.indexOf('{devPortfolioPreview}')).toBeLessThan(routerSource.indexOf('<Route path="/demo/identity"'));
  });

  it('uses registered routes for Portfolio navigation', () => {
    expect(holdingsSource).toContain('to="/market/discovery"');
    expect(holdingsSource).not.toContain('to="/market"');
    expect(holdingsSource).not.toContain('to="/activity"');
  });
});
