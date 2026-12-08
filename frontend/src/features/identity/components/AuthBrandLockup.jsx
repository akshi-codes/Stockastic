import { Link } from 'react-router-dom';
import { BrandLogo } from '../../../components/layout/BrandLogo';

export const authBrandPanelPadding = 'px-7 py-7 sm:px-10 sm:py-8 lg:px-[3.26vw] lg:py-9';

export function AuthBrandLockup() {
  return (
    <Link to="/" aria-label="Stockastic home" className="relative z-10 inline-flex w-fit items-center gap-2 rounded-[var(--radius-sm)] text-[var(--color-brand-white)] focus-visible:ring-2 focus-visible:ring-[var(--color-brand-red-orange)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--color-brand-solid-blue)]">
      <BrandLogo size="lg" />
    </Link>
  );
}
