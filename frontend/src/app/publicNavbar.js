import { stockSearch } from '../features/market/stockSearch';

export const landingNavbarProps = Object.freeze({
  className: 'site-navbar-landing',
  brandHref: '/',
  links: Object.freeze([]),
  secondaryAction: { label: 'Log in', to: '/sign-in' },
  primaryAction: null,
});

export const publicNavbarProps = Object.freeze({
  className: 'site-navbar-landing',
  brandHref: '/',
  links: Object.freeze([
    { label: 'Markets', to: '/market/discovery' },
    { label: 'Platforms', to: '/market/discovery' },
    { label: 'Insights', to: '/market/discovery' },
    { label: 'Company', to: '/sign-in' },
  ]),
  search: Object.freeze({ ...stockSearch, id: 'landing-stock-search' }),
});
