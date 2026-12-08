import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { Navbar } from '../../src/components/layout/Navbar';
import { Footer } from '../../src/components/layout/Footer';
import { publicNavbarProps } from '../../src/app/publicNavbar';
import { SiteShell } from '../../src/app/SiteShell';
import { landingNavbarProps } from '../../src/app/publicNavbar';
import { MarketDiscoveryShell } from '../../src/app/MarketDiscoveryShell';
import { LandingPage } from '../../src/features/landing/screens/LandingPage';
import { Provider } from 'react-redux';
import { configureStore } from '@reduxjs/toolkit';
import sessionReducer, { authenticated } from '../../src/store/sessionSlice';

const marketStore = (status) => configureStore({
  reducer: { session: sessionReducer },
  preloadedState: { session: { status, user: null, claims: [], generation: 0 } },
});
const renderMarket = (store) => renderToStaticMarkup(<Provider store={store}><MemoryRouter initialEntries={['/market/discovery']}><MarketDiscoveryShell><p>Market content</p></MarketDiscoveryShell></MemoryRouter></Provider>);

describe('shared Stockastic navigation', () => {
  it('links both brand logos to the landing page', () => {
    const html = renderToStaticMarkup(<MemoryRouter initialEntries={['/market/discovery']}><Navbar /><Footer /></MemoryRouter>);
    const navbarBrand = html.match(/<a[^>]*class="site-brand"[^>]*>/)?.[0];
    const footerBrand = html.match(/<a[^>]*class="site-brand site-brand-footer"[^>]*>/)?.[0];
    expect(navbarBrand).toContain('href="/"');
    expect(footerBrand).toContain('href="/"');
    expect(html).toContain('Log in');
  });

  it('preserves the full navbar configuration for other pages', () => {
    expect(publicNavbarProps.className).toBe('site-navbar-landing');
    expect(publicNavbarProps.brandHref).toBe('/');
    expect(publicNavbarProps.links.map(({ label }) => label)).toEqual(['Markets', 'Platforms', 'Insights', 'Company']);
    expect(publicNavbarProps.search).toMatchObject({ id: 'landing-stock-search', to: '/market/discovery' });
    expect(publicNavbarProps.search.suggest).toBeTypeOf('function');
  });

  it('marks only Markets current when other links share its destination', () => {
    const html = renderToStaticMarkup(<MemoryRouter initialEntries={['/market/discovery']}><Navbar {...publicNavbarProps} /></MemoryRouter>);
    const links = html.match(/<nav[^>]*>.*?<\/nav>/)?.[0] || '';
    expect(links.match(/class="is-active"/g)).toHaveLength(1);
    expect(links.match(/aria-current="page"/g)).toHaveLength(1);
    expect(links).toMatch(/class="is-active"[^>]*>Markets<\/a>/);
  });

  it('assembles one shared navbar and footer around route content', () => {
    const html = renderToStaticMarkup(<MemoryRouter><SiteShell><main>Page content</main></SiteShell></MemoryRouter>);
    expect(html.match(/class="site-navbar(?: |")/g)).toHaveLength(1);
    expect(html.match(/class="site-footer"/g)).toHaveLength(1);
    expect(html).toContain('Page content');
  });

  it('renders a minimal landing navbar while keeping its content and footer', () => {
    const html = renderToStaticMarkup(<MemoryRouter><LandingPage /></MemoryRouter>);
    const header = html.match(/<header.*?<\/header>/)?.[0];
    expect(header).toContain('Stockastic');
    expect(header).toContain('href="/sign-in"');
    expect(header).not.toMatch(/<nav|role="search"|Start trading/);
    expect(html).toContain('class="site-footer"');
    expect(html).toMatch(/href="\/identity\/register">Start trading/);
    expect(html).toMatch(/href="\/identity\/register">Create account/);
    expect(html).toMatch(/href="\/market\/discovery">Explore markets/);
    expect(landingNavbarProps.primaryAction).toBeNull();
  });

  it.each(['anonymous', 'signed-out', 'expired', 'revoked', 'unavailable'])('offers guest actions for %s market sessions without a footer or linked brand', (status) => {
    const html = renderMarket(marketStore(status));
    expect(html).toMatch(/href="\/sign-in">Log in/);
    expect(html).toMatch(/href="\/identity\/register">Register/);
    expect(html).toContain('role="search"');
    expect(html).toContain('Primary navigation');
    expect(html).toContain('<span class="site-brand">');
    expect(html).not.toMatch(/<a[^>]*class="site-brand"|Stockastic home|site-footer|Log out/);
  });

  it('hides market actions during bootstrap and replaces them after authentication', () => {
    const store = marketStore('bootstrapping');
    expect(renderMarket(store)).not.toMatch(/site-navbar-actions|Log in|Register|Log out/);
    store.dispatch(authenticated({ user: { role: 'INVESTOR' }, claims: [] }));
    const html = renderMarket(store);
    expect(html).not.toMatch(/>Log in<|>Register</);
    expect(html).toMatch(/<button type="button"[^>]*aria-describedby="[^"]+">Log out<\/button>/);
    expect(html).toContain('Logout is not implemented yet.');
    expect(html).not.toContain('site-footer');
  });

  it('renders the placeholder action without a navigation target', () => {
    const html = renderToStaticMarkup(<MemoryRouter><Navbar links={[]} secondaryAction={null} primaryAction={null} buttonAction={{ label: 'Log out', description: 'Logout is not implemented yet.' }} /></MemoryRouter>);
    const button = html.match(/<button[^>]*>Log out<\/button>/)?.[0];
    expect(button).toContain('type="button"');
    expect(button).not.toMatch(/href=|formaction=/);
  });
});
