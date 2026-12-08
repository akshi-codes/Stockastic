import { describe, expect, it, vi } from 'vitest';

vi.mock('../../src/api/gatewayClient', () => ({
  gatewayRequest: vi.fn((request) => request),
}));

import { marketApi } from '../../src/features/market/api';
import { quoteDetailPath } from '../../src/features/market/routePaths';
import { gatewayRequest } from '../../src/api/gatewayClient';

describe('MD-US-004 discovery navigation', () => {
  it('navigates with the server-derived, URL-encoded public listing code', () => {
    expect(quoteDetailPath('ABC&CO.NS')).toBe('/market/stocks/ABC%26CO.NS');
    expect(quoteDetailPath('500228.BO')).toBe('/market/stocks/500228.BO');
  });

  it('uses the shared Gateway adapter for the selected canonical listing code', () => {
    const request = marketApi.quote('ABC&CO.NS');

    expect(request).toEqual({
      method: 'GET',
      url: '/api/v1/market/quotes/ABC%26CO.NS',
    });
    expect(gatewayRequest).toHaveBeenCalledWith(request);
  });
});
