import { Link } from 'react-router-dom';
import { BrandLogo } from './BrandLogo';

const footerGroups = Object.freeze([
  { title: 'Products', links: [['Markets', '/market/discovery'], ['Platforms', '/market/discovery'], ['Pricing', '/sign-in'], ['API access', '/sign-in']] },
  { title: 'Company', links: [['About Stockastic', '/sign-in'], ['Careers', '/sign-in'], ['Contact', '/sign-in'], ['Press', '/sign-in']] },
  { title: 'Resources', links: [['Market insights', '/market/discovery'], ['Trading guides', '/market/discovery'], ['Help centre', '/sign-in'], ['Status', '/sign-in']] },
]);

export function Footer() {
  return <footer className="site-footer">
    <div className="site-footer-inner">
      <div className="site-footer-brand">
        <Link className="site-brand site-brand-footer" to="/"><BrandLogo /></Link>
        <p>Investing, made clear.</p>
      </div>
      <div className="site-footer-groups">
        {footerGroups.map((group) => <section key={group.title} aria-labelledby={`footer-${group.title.toLowerCase()}`}><h2 id={`footer-${group.title.toLowerCase()}`}>{group.title}</h2>{group.links.map(([label, to]) => <Link key={label} to={to}>{label}</Link>)}</section>)}
      </div>
    </div>
    <div className="site-footer-bottom"><span>© {new Date().getFullYear()} Stockastic</span><span>Terms &nbsp; Privacy &nbsp; Risk disclosure &nbsp; Accessibility</span><span>India • Global</span></div>
  </footer>;
}
