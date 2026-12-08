import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const filters = readFileSync(new globalThis.URL('../../src/features/market/components/DiscoveryFilters.jsx', import.meta.url), 'utf8');
const tokens = readFileSync(new globalThis.URL('../../src/design/tokens.css', import.meta.url), 'utf8');
const styles = readFileSync(new globalThis.URL('../../src/features/market/market.css', import.meta.url), 'utf8');

describe('MD-US-002 responsive discovery contract', () => {
  it('retains reflow-safe layout and shared 320px/200% foundations', () => {
    expect(filters).toMatch(/discovery-controls/);
    expect(styles).toMatch(/min-width: 768px/);
    expect(styles).toMatch(/max-width: 1023px/);
    expect(styles).toMatch(/max-width: 767px/);
    expect(tokens).toMatch(/max-width: 767px/);
    expect(tokens).toMatch(/overflow-wrap: anywhere/);
  });
});
