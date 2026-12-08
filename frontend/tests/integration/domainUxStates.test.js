import { describe, expect, it } from 'vitest';
import { fixtureManifest } from '../fixtures/fixtureManifest';
import { identityStates } from '../../src/features/identity/state';
import { freshnessLabel } from '../../src/features/market/state';
import { valueMeaning, WALLET_VIEW_STATES, isWalletViewState, walletStateLabel } from '../../src/features/portfolio/state';
import { PORTFOLIO_PRESENTATION_FIXTURE } from '../../src/features/portfolio/screens/HoldingsScreen';
describe('normalized UX state coverage', () => { it('defines all seven outcomes', () => expect(fixtureManifest.outcomes).toEqual(['loading','success','empty','validation','denied','unavailable','failure'])); });
describe('domain data meanings', () => { it('shares the state vocabulary and distinguishes stale and zero values', () => { expect(identityStates).toEqual(fixtureManifest.outcomes); expect(freshnessLabel({ kind: 'stale' })).toBe('Stale'); expect(valueMeaning(0)).toBe('zero'); expect(valueMeaning(100, { unavailable: true })).toBe('unavailable'); }); });
describe('Portfolio wallet meanings', () => {
  it('covers normalized request states plus zero, delayed, stale, and not-yet-loaded', () => {
    expect(WALLET_VIEW_STATES).toEqual(expect.arrayContaining([
      ...fixtureManifest.outcomes,
      'zero',
      'delayed',
      'stale',
      'not-yet-loaded',
    ]));
    expect(valueMeaning(undefined)).toBe('not-yet-loaded');
    expect(valueMeaning(100, { delayed: true })).toBe('delayed');
    expect(valueMeaning(100, { stale: true })).toBe('stale');
    expect(valueMeaning(0, { unavailable: true })).toBe('unavailable');
  });

  it('keeps wallet meanings explicit and text-based', () => {
    WALLET_VIEW_STATES.forEach((state) => {
      expect(isWalletViewState(state)).toBe(true);
      expect(walletStateLabel(state)).toEqual(expect.any(String));
    });
    expect(isWalletViewState('unknown')).toBe(false);
    expect(walletStateLabel('unknown')).toContain('could not be loaded');
  });
});
describe('Portfolio presentation fixture', () => {
  it('contains only synthetic, local presentation data for the dashboard', () => {
    expect(PORTFOLIO_PRESENTATION_FIXTURE.totalValue).toBeGreaterThan(0);
    expect(PORTFOLIO_PRESENTATION_FIXTURE.holdings).toHaveLength(4);
    expect(PORTFOLIO_PRESENTATION_FIXTURE.allocation.reduce((total, item) => total + item.value, 0)).toBe(100);
  });
});
