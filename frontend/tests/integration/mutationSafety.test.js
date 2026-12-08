import { describe, expect, it } from 'vitest';
import { beginMutation, canSubmit, completeMutation } from '../../src/features/trading/state';
describe('mutation safety', () => { it('blocks duplicate pending submission', () => expect(canSubmit({ mutation: { status: 'pending', submitted: true } })).toBe(false)); });
describe('authoritative mutation lifecycle', () => { it('does not replay and retains the service result', () => { const initial = { mutation: { status: 'idle', submitted: false, authoritativeResult: null } }; const pending = beginMutation(initial); expect(pending.mutation.status).toBe('pending'); expect(beginMutation(pending)).toBe(pending); expect(completeMutation(pending, { status: 'accepted' }).mutation.authoritativeResult.status).toBe('accepted'); }); });
