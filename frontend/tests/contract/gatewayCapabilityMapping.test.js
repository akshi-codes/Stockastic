import { describe, expect, it } from 'vitest';
import { capabilityRegistry } from '../../src/api/capabilityRegistry';
describe('Gateway capability mapping', () => {
  it('maps every capability to one owner and canonical frontend route', () => {
    capabilityRegistry.forEach((entry) => {
      expect(entry.frontendRoute).toMatch(/^\//);
      expect(['Identity', 'Market Data', 'Trading', 'Portfolio']).toContain(entry.domainOwner);
      expect(entry.authGate).toMatch(/^(public|authenticated|kyc|admin)$/);
      expect(entry.contractVersion).toBe('v1');
      expect(entry.compatibilityWindow).toContain(entry.contractVersion);
      expect(entry.errorBehavior).toContain('correlation');
    });
  });
  it('uses only domain-prefixed Gateway v1 paths', () => capabilityRegistry.forEach((entry) => {
    expect(entry.gatewayPath).toMatch(/^\/api\/v1\/(identity|market|trading|portfolio|admin)(\/|$)/);
    expect(entry.gatewayPath).not.toMatch(/https?:\/\/|localhost|database|direct/i);
  }));
  it('covers all baseline capability groups', () => expect(capabilityRegistry.map((entry) => entry.capability)).toEqual(expect.arrayContaining([
    'identity.auth', 'identity.currentUser', 'identity.profile', 'identity.kyc', 'identity.adminKyc', 'market.stocks', 'market.quotes', 'market.history', 'market.indicators', 'market.displayStream', 'trading.orders', 'trading.watchlists', 'trading.alerts', 'trading.automations', 'portfolio.summary', 'portfolio.holdings', 'portfolio.wallet', 'portfolio.bankAccounts', 'portfolio.ledger',
  ])));
  it('maps the wallet view only to the approved Portfolio Gateway capability', () => {
    const wallet = capabilityRegistry.find((entry) => entry.capability === 'portfolio.wallet');
    expect(wallet).toMatchObject({
      frontendRoute: '/portfolio/wallet',
      gatewayPath: '/api/v1/portfolio/wallet',
      authGate: 'authenticated',
      contractVersion: 'v1',
    });
    expect(JSON.stringify(wallet)).not.toContain('/internal/v1/portfolio/account-wallet');
  });
});
