export function mockGateway(overrides = {}) { const calls = []; return { calls, request: async (config = {}) => { calls.push(config); const result = overrides[config.url]; if (result instanceof Error) throw result; return typeof result === 'function' ? result(config) : result ?? {}; } }; }
export const gatewayOnly = (url) => /^\/api\/v\d+\//.test(url) && !url.startsWith('//');
export const gatewayResponse = (data, status = 200) => ({ data, status, headers: { 'X-Correlation-Id': 'fixture-correlation' } });
