import { marketApi } from './api';

export const stockSearch = {
  to: '/market/discovery',
  placeholder: 'Search stocks...',
  suggest: (query) => marketApi.stocks({ q: query, page: 1, pageSize: 6, sort: 'symbol' }),
};
