import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';

const route = readFileSync(new globalThis.URL('../../src/routes/ProtectedRoute.jsx', import.meta.url), 'utf8');
const message = readFileSync(new globalThis.URL('../../src/components/feedback/StateMessage.jsx', import.meta.url), 'utf8');

describe('session recovery responsive stability', () => {
  it('uses the shared fluid state primitive at mobile, tablet, and desktop routes', () => {
    expect(route).toMatch(/BootstrapPage/);
    expect(route).toMatch(/UnavailablePage/);
    expect(message).toMatch(/min-w-0/);
    expect(message).not.toMatch(/w-\[[0-9]+px\]/);
  });
});
