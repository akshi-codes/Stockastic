import { describe, expect, it } from 'vitest';
import { serializeDiscoveryQuery } from '../../../../src/features/market/api';

describe('MD-US-002 discovery query serialization', () => {
  it('keeps only approved Gateway query keys and omits blank values', () => {
    expect(serializeDiscoveryQuery({ q: ' rel ', exchange: 'NSE', sort: 'name:desc', page: 2, pageSize: 20, marketCap: 100, directUrl: 'http://service', sector: '' }))
      .toEqual({ q: ' rel ', exchange: 'NSE', sort: 'name:desc', page: 2, pageSize: 20 });
  });
});
