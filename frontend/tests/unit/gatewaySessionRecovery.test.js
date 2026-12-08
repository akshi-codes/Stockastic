import { describe, expect, it } from 'vitest';
import { readFileSync } from 'node:fs';

const source = readFileSync(new globalThis.URL('../../src/api/gatewayClient.js', import.meta.url), 'utf8');

describe('Gateway session recovery contract', () => {
  it('limits recovery to one replay of safe methods', () => {
    expect(source).toMatch(/new Set\(\['get', 'head', 'options'\]\)/);
    expect(source).toMatch(/!original\._sessionRetry && safeMethods\.has\(method\)/);
    expect(source).toMatch(/_sessionRetry: true/);
    expect(source).not.toMatch(/safeMethods.*post/);
  });

  it('removes stale Authorization before the current memory token is attached', () => {
    expect(source).toMatch(/withoutAuthorization/);
    expect(source).toMatch(/key\.toLowerCase\(\) === 'authorization'/);
    expect(source).toMatch(/setAccessToken\(result\.accessToken\)/);
  });

  it('only enters recovery for a 401 and keeps refresh non-recursive', () => {
    expect(source).toMatch(/status === 401/);
    expect(source).toMatch(/skipSessionRefresh: true/);
    expect(source).not.toMatch(/status === 403.*refreshSession/s);
  });
});
