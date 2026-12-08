import { describe, expect, it } from 'vitest';
import { routeRegistry, findRoute } from '../../src/routes/routeRegistry';
import { authenticatedDestination, demoAliases, safeReturnDestination } from '../../src/routes/redirectPolicy';
import { handleSessionStatus, listenForSessionInvalidation } from '../../src/store/sessionEffects';
import { SESSION_STATES } from '../../src/store/sessionSlice';

describe('route and session contract', () => {
  it('declares one owner and an authorization outcome for canonical routes', () => {
    expect(new Set(routeRegistry.map((route) => route.route)).size).toBe(routeRegistry.length);
    routeRegistry.filter((route) => !route.alias).forEach((route) => {
      expect(route.owner).toBeTruthy();
      expect(['public', 'authenticated', 'kyc', 'admin']).toContain(route.authorization);
      expect(['success', 'sign-in', 'denied', 'unavailable', 'not-found']).toContain(route.deepLinkOutcome);
    });
  });

  it('resolves direct deep links and aliases without exposing query data', () => {
    expect(findRoute('/portfolio/holdings').owner).toBe('Portfolio');
    expect(findRoute('/market/stocks/AAPL').owner).toBe('Market Data');
    expect(findRoute('/demo/market').alias).toBe('/market/discovery');
    expect(safeReturnDestination('/portfolio?accountNumber=private')).toBe('/portfolio');
    expect(safeReturnDestination('//evil.test')).toBe('/market/discovery');
    expect(Object.keys(demoAliases)).toHaveLength(4);
  });

  it('allows only a server-role-authorized internal return target after sign-in', () => {
    expect(authenticatedDestination({ role: 'INVESTOR' }, '?returnTo=/portfolio/holdings')).toBe('/portfolio/holdings');
    expect(authenticatedDestination({ role: 'INVESTOR' }, '?returnTo=/admin/kyc')).toBe('/market/discovery');
    expect(authenticatedDestination({ role: 'ADMIN' })).toBe('/admin/kyc');
    expect(authenticatedDestination({ role: 'ADMIN' }, '?returnTo=//evil.test')).toBe('/admin/kyc');
  });

  it('supports the declared session lifecycle and safe status transitions', () => {
    expect(SESSION_STATES).toEqual(expect.arrayContaining(['bootstrapping', 'anonymous', 'authenticated', 'expired', 'revoked', 'signed-out']));
    const actions = [];
    handleSessionStatus((action) => actions.push(action.type), 401);
    handleSessionStatus((action) => actions.push(action.type), 403);
    expect(actions).toEqual(['session/expired', 'session/revoked']);
  });

  it('fails closed when cross-tab coordination is unavailable', () => {
    const actions = [];
    const cleanup = listenForSessionInvalidation((action) => actions.push(action.type));
    expect(typeof cleanup).toBe('function');
    cleanup();
    expect(actions).toEqual([]);
  });
});
