import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';
const tokens = readFileSync(new globalThis.URL('../../src/design/tokens.css', import.meta.url), 'utf8');
describe('trading preview responsive contract', () => {
  it('inherits the shared responsive and focus foundations', () => {
    expect(tokens).toMatch(/max-width: 767px/);
    expect(tokens).toMatch(/:focus-visible/);
  });
});
