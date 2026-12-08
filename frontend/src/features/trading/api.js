import { createIdempotencyKey, gatewayRequest } from '../../api/gatewayClient';
export const tradingApi = Object.freeze({
  orders: () => gatewayRequest({ method: 'GET', url: '/api/v1/trading/orders' }),
  // Activity is a view over the service-owned orders resource; no new public path is invented here.
  activity: () => gatewayRequest({ method: 'GET', url: '/api/v1/trading/orders' }),
  previewOrder: (order) => gatewayRequest({ method: 'POST', url: '/api/v1/trading/orders/preview', data: order }),
  submitOrder: (order, idempotencyKey = createIdempotencyKey()) => gatewayRequest({ method: 'POST', url: '/api/v1/trading/orders', data: order, headers: { 'Idempotency-Key': idempotencyKey } }),
});
