import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';

const source = readFileSync(new globalThis.URL('../../src/features/identity/screens/LoginScreen.jsx', import.meta.url), 'utf8');

describe('sign-in responsive contract', () => {
  it('uses a single-column fluid container suitable for 320px and 200 percent zoom', () => {
    expect(source).toMatch(/w-full max-w-\[31\.25rem\] min-w-0/);
    expect(source).toMatch(/p-0 sm:p-4/);
    expect(source).toMatch(/lg:p-0/);
    expect(source).toMatch(/lg:grid-cols-\[42\.36%_57\.64%\]/);
    expect(source).toMatch(/min-w-0/);
    expect(source).not.toMatch(/min-w-\[\d+px\]/);
  });
});
