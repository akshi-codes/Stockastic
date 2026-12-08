export const DISCOVERY_DEFAULT_PAGE_SIZE = 20;
export const DISCOVERY_SORT_FIELDS = Object.freeze(['symbol', 'name', 'exchange', 'market', 'sector']);
export const DISCOVERY_FILTER_KEYS = Object.freeze(['exchange', 'market', 'sector']);
export const DISCOVERY_FILTER_VALUES = Object.freeze({
  exchange: ['NSE', 'BSE'],
  market: ['INDIA'],
  sector: ['Automobile and Auto Components', 'Capital Goods', 'Chemicals', 'Commodities', 'Construction', 'Construction Materials', 'Consumer Discretionary', 'Consumer Durables', 'Consumer Services', 'Energy', 'Fast Moving Consumer Goods', 'Financial Services', 'Healthcare', 'Industrials', 'Information Technology', 'Metals & Mining', 'Oil Gas & Consumable Fuels', 'Power', 'Realty', 'Services', 'Telecommunication', 'Utilities'],
});
export const DISCOVERY_MESSAGES = Object.freeze({ empty: 'No active stocks match your search.', validation: 'Check your search and filter values.' });
