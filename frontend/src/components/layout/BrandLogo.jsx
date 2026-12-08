import './brandLogo.css';

export function BrandLogo({ size = 'md' }) {
  return <span className={`brand-logo brand-logo-${size}`}>
    <img className="brand-logo-name" src="/assets/logos/Custom%20Logo/name_logo_white.png" alt="Stockastic" />
  </span>;
}
