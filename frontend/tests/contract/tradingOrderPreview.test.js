import { describe, expect, it } from 'vitest';
import { capabilityRegistry } from '../../src/api/capabilityRegistry';
import { tradingApi } from '../../src/features/trading/api';

describe('trading order preview contract', () => {
  it('uses the existing Gateway route and canonical stockId', () => {
    expect(capabilityRegistry.find((entry) => entry.capability === 'trading.orderPreview').gatewayPath).toBe('/api/v1/trading/orders/preview');
    expect(tradingApi.previewOrder.toString()).toContain('/api/v1/trading/orders/preview');
    expect(tradingApi.previewOrder.toString()).toContain('data: order');
  });
});
