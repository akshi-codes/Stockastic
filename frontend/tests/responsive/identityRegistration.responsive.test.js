import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
import { breakpoints } from '../../src/design/theme';

const tokens = readFileSync(new globalThis.URL('../../src/design/tokens.css', import.meta.url), 'utf8');
const screen = readFileSync(new globalThis.URL('../../src/features/identity/screens/RegistrationScreen.jsx', import.meta.url), 'utf8');

describe('identity registration responsive evidence', () => {
  it('retains the approved mobile and zoom foundations', () => {
    expect(breakpoints.mobile).toBe('320px');
    expect(tokens).toMatch(/max-width: 767px/);
    expect(tokens).toMatch(/overflow-wrap: anywhere/);
    expect(screen).toMatch(/max-w-\[39\.25rem\]/);
    expect(screen).toMatch(/px-5/);
    expect(screen).toMatch(/lg:grid-cols-\[57\.64%_42\.36%\]/);
    expect(screen).toMatch(/type="submit"/);
  });
});
