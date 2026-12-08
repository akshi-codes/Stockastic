import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
const source = readFileSync(new globalThis.URL('../../src/features/trading/screens/OrderScreen.jsx', import.meta.url), 'utf8');
describe('trading preview accessibility contract', () => {
  it('associates errors, announces status, and keeps controls semantic', () => {
    expect(source).toMatch(/aria-describedby/);
    expect(source).toMatch(/StatusAnnouncement/);
    expect(source).toMatch(/<button/);
    expect(source).toMatch(/<form/);
  });
});
