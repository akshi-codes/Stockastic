import { Navbar } from '../components/layout/Navbar';
import { Footer } from '../components/layout/Footer';
import { publicNavbarProps } from './publicNavbar';

export function SiteShell({ children, className = '', navbarProps = publicNavbarProps, showFooter = true }) {
  return <div className={`app-shell${className ? ` ${className}` : ''}`}>
    <Navbar {...navbarProps} />
    {children}
    {showFooter && <Footer />}
  </div>;
}
