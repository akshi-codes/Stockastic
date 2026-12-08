import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';

const pages = readFileSync(new globalThis.URL('../../src/routes/fallbackPages.jsx', import.meta.url), 'utf8');
const stateMessage = readFileSync(new globalThis.URL('../../src/components/feedback/StateMessage.jsx', import.meta.url), 'utf8');

describe('session recovery accessibility', () => {
  it('uses named live regions, non-color icons, and explicit actions', () => {
    expect(stateMessage).toMatch(/aria-live="polite"/);
    expect(stateMessage).toMatch(/aria-atomic="true"/);
    expect(stateMessage).toMatch(/aria-describedby/);
    expect(pages).toMatch(/role="alert"/);
    expect(pages).toMatch(/Sign in again/);
  });
});
