export const marketStockDiscoverySuccess = {
  items: [{ stockId: '00000000-0000-0000-0000-000000000001', symbol: 'RELIANCE', name: 'Reliance Industries Ltd.', exchange: 'NSE', market: 'INDIA', sector: 'Oil & Gas', currency: 'INR', instrumentType: 'EQUITY', status: 'ACTIVE' }],
  page: { number: 1, pageSize: 20, totalItems: 1, totalPages: 1, hasNext: false, hasPrevious: false },
};
export const marketStockDiscoveryEmpty = { items: [], page: { number: 1, pageSize: 20, totalItems: 0, totalPages: 0, hasNext: false, hasPrevious: false } };
export const marketStockDiscoveryError = { code: 'INVALID_PAGE', message: 'Page must be at least 1.', fieldErrors: [], retryable: false };
