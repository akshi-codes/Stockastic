import { beforeEach, describe, expect, it } from 'vitest';
import { bootstrapSession, resetSessionBootstrapForTests } from '../../src/store/sessionEffects';
import { adminCurrentUser, investorCurrentUser } from '../helpers/session';

describe('authoritative session bootstrap', () => {
  beforeEach(() => resetSessionBootstrapForTests());

  it('normalizes the flat /me response and deduplicates Strict Mode startup', async () => {
    const actions = [];
    let calls = 0;
    const request = async () => { calls += 1; return investorCurrentUser; };
    const first = bootstrapSession((action) => actions.push(action), request);
    const second = bootstrapSession((action) => actions.push(action), request);
    expect(first).toBe(second);
    await first;
    expect(calls).toBe(1);
    expect(actions.at(-1).type).toBe('session/authenticated');
    expect(actions.at(-1).payload.user.role).toBe('INVESTOR');
  });

  it('supports non-investor null fields and maps denial/unavailability distinctly', async () => {
    const successful = [];
    await bootstrapSession((action) => successful.push(action), async () => adminCurrentUser);
    expect(successful.at(-1).payload.user.kycStatus).toBeNull();

    resetSessionBootstrapForTests();
    const denied = [];
    await bootstrapSession((action) => denied.push(action), async () => { throw { status: 403 }; });
    expect(denied.at(-1).type).toBe('session/revoked');

    resetSessionBootstrapForTests();
    const failed = [];
    await bootstrapSession((action) => failed.push(action), async () => { throw { status: 503 }; });
    expect(failed.at(-1).type).toBe('session/unavailable');
  });
});
