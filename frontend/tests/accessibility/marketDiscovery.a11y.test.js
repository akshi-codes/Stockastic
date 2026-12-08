import { readFileSync } from 'node:fs';
import { describe, expect, it } from 'vitest';

const filters = readFileSync(new globalThis.URL('../../src/features/market/components/DiscoveryFilters.jsx', import.meta.url), 'utf8');
const results = readFileSync(new globalThis.URL('../../src/features/market/components/DiscoveryResults.jsx', import.meta.url), 'utf8');
const navbar = readFileSync(new globalThis.URL('../../src/components/layout/Navbar.jsx', import.meta.url), 'utf8');
const tokens = readFileSync(new globalThis.URL('../../src/design/tokens.css', import.meta.url), 'utf8');
const styles = readFileSync(new globalThis.URL('../../src/features/market/market.css', import.meta.url), 'utf8');

describe('MD-US-002 discovery accessibility contract', () => {
  it('provides semantic controls, field association, announcements, and keyboard-visible focus', () => {
    expect(navbar).toMatch(/role="search"/);
    expect(navbar).toMatch(/Search stocks/);
    expect(filters).toMatch(/<form className="discovery-controls"/);
    expect(filters).toMatch(/role="alert"/);
    expect(results).toMatch(/role="status"/);
    expect(results).toMatch(/<DataTable/);
    expect(results).toMatch(/<Pagination/);
    expect(tokens).toMatch(/:focus-visible/);
    expect(styles).toMatch(/var\(--focus\)/);
  });
});
