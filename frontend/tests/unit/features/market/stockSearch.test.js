import { describe, expect, it, vi } from 'vitest';

const { stocks } = vi.hoisted(() => ({ stocks: vi.fn().mockResolvedValue({ items: [] }) }));
vi.mock('../../../../src/features/market/api', () => ({ marketApi: { stocks } }));

import { stockSearch } from '../../../../src/features/market/stockSearch';

describe('shared stock search', () => {
  it('requests stock suggestions from the Gateway-backed market API', async () => {
    await stockSearch.suggest('RE');
    expect(stocks).toHaveBeenCalledWith({ q: 'RE', page: 1, pageSize: 6, sort: 'symbol' });
    expect(stockSearch.to).toBe('/market/discovery');
  });
});
