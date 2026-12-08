import { createContext, useContext } from 'react';
import { BrowserRouter, Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { ProtectedRoute } from './ProtectedRoute';
import { NotFoundPage } from './fallbackPages';
import { findRoute, routeRegistry } from './routeRegistry';
import { IdentityPublicRoutes } from '../features/identity/publicRoutes';
import { MarketPublicRoutes } from '../features/market/publicRoutes';
import { identityRoutes, identityPublicRoutes } from '../features/identity/routes';
import { marketRoutes } from '../features/market/routes';
import { tradingRoutes } from '../features/trading/routes';
import { portfolioRoutes } from '../features/portfolio/routes';
import { SiteShell } from '../app/SiteShell';
import { MarketDiscoveryShell } from '../app/MarketDiscoveryShell';
import { LandingPage } from '../features/landing/screens/LandingPage';
import '../features/landing/landing.css';
import { HoldingsScreen, PORTFOLIO_PRESENTATION_FIXTURE } from '../features/portfolio/screens/HoldingsScreen';
import { AppShell } from '../components/layout/AppShell';

const RouteMetadataContext = createContext({ current: null, routes: routeRegistry });
export const useRouteMetadata = () => useContext(RouteMetadataContext);
function RouteMetadataProvider({ children }) { const location = useLocation(); return <RouteMetadataContext.Provider value={{ current: findRoute(location.pathname), routes: routeRegistry }}>{children}</RouteMetadataContext.Provider>; }
const PublicShell = ({ title, children, hideTitle = false, compact = false, immersive = false }) => immersive
  ? <AppShell className="bg-[var(--color-surface-base)] [&>main]:!p-0">{children}</AppShell>
  : <SiteShell className="public-shell"><main className={`public-content${compact ? ' public-content-compact' : ''}`}>{!hideTitle && <h1>{title}</h1>}{children}</main></SiteShell>;
const InvestorShell = ({ title, children }) => <SiteShell><main className="app-content"><div className="sr-only" aria-live="polite">{title} page</div>{children}</main></SiteShell>;
const AliasRedirect = ({ to }) => <Navigate replace to={to} />;
const shell = (title, element) => <InvestorShell title={title}>{element}</InvestorShell>;
const marketShell = (element) => <SiteShell className="market-app"><div className="market-layout-content">{element}</div></SiteShell>;

/**
 * Development-only visual verification route. The import.meta.env.DEV guard
 * prevents this fixture-backed preview from being registered in production.
 */
export function AppRouter() {
  const profile = identityRoutes.find((route) => route.path === '/identity/profile');
  const kyc = identityRoutes.find((route) => route.path === '/identity/kyc');
  const devPortfolioPreview = import.meta.env.DEV ? <Route path="/dev/portfolio-preview" element={shell('Portfolio preview', <HoldingsScreen state="success" snapshot={PORTFOLIO_PRESENTATION_FIXTURE} />)} /> : null;
  return <BrowserRouter><RouteMetadataProvider><Routes>
    <Route path="/" element={<LandingPage />} />
    <Route path="/sign-in" element={<PublicShell title="Sign in" immersive><IdentityPublicRoutes /></PublicShell>} />
    {identityPublicRoutes.map(({ path, element }) => <Route key={path} path={path} element={<PublicShell title="Create investor account" immersive>{element}</PublicShell>} />)}
    <Route path="/market/discovery" element={<MarketDiscoveryShell><MarketPublicRoutes /></MarketDiscoveryShell>} />
    {marketRoutes.map(({ path, element }) => <Route key={path} path={path} element={marketShell(element)} />)}
    <Route element={<ProtectedRoute />}>
      <Route path="/identity/profile" element={shell('Profile', profile.element)} />
      <Route element={<ProtectedRoute authorization="kyc" />}><Route path="/identity/kyc" element={shell('KYC', kyc.element)} /></Route>
      <Route element={<ProtectedRoute authorization="admin" />}><Route path="/admin/kyc" element={<InvestorShell title="KYC administration">{identityRoutes.find((route) => route.path === '/admin/kyc').element}</InvestorShell>} /></Route>
      {tradingRoutes.map(({ path, element }) => <Route key={path} path={path} element={shell('Trading', element)} />)}
      {portfolioRoutes.map(({ path, element }) => <Route key={path} path={path} element={shell('Portfolio', element)} />)}
      {devPortfolioPreview}
      <Route path="/demo/trading" element={<AliasRedirect to="/trading/orders" />} />
      <Route path="/demo/portfolio" element={<AliasRedirect to="/portfolio" />} />
    </Route>
    <Route path="/demo/identity" element={<AliasRedirect to="/sign-in" />} />
    <Route path="/demo/market" element={<AliasRedirect to="/market/discovery" />} />
    <Route path="*" element={shell('Not found', <NotFoundPage />)} />
  </Routes></RouteMetadataProvider></BrowserRouter>;
}
