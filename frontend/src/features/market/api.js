import { gatewayRequest } from "../../api/gatewayClient";
const DISCOVERY_KEYS = new Set([
  "q",
  "exchange",
  "market",
  "sector",
  "sort",
  "page",
  "pageSize",
]);
export const serializeDiscoveryQuery = (params = {}) =>
  Object.fromEntries(
    Object.entries(params).filter(
      ([key, value]) =>
        DISCOVERY_KEYS.has(key) && value !== undefined && value !== "",
    ),
  );
export const marketApi = Object.freeze({
  stocks: (params = {}) =>
    gatewayRequest({
      method: "GET",
      url: "/api/v1/market/stocks",
      params: serializeDiscoveryQuery(params),
    }),
  quote: (symbol) =>
    gatewayRequest({
      method: "GET",
      url: `/api/v1/market/quotes/${encodeURIComponent(symbol)}`,
    }),
  history: (symbol) =>
    gatewayRequest({
      method: "GET",
      url: `/api/v1/market/history/${encodeURIComponent(symbol)}`,
    }),
  indicators: (symbol) =>
    gatewayRequest({
      method: "GET",
      url: `/api/v1/market/indicators/${encodeURIComponent(symbol)}`,
    }),
});
export const createDisplayStream = (
  stockIds = [],
  WebSocketImpl = globalThis.WebSocket,
) => {
  if (!WebSocketImpl) return { status: "unavailable", close: () => {} };
  const visibleStockIds = Array.from(
    new Set(Array.isArray(stockIds) ? stockIds : [stockIds].filter(Boolean)),
  );
  const socket = new WebSocketImpl("/api/v1/market/stream");
  return {
    socket,
    status: "connecting",
    visibleStockIds,
    close: () => socket.close(),
  };
};
