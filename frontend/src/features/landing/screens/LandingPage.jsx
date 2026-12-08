import { useEffect, useRef, useState } from 'react';
import { SiteShell } from '../../../app/SiteShell';
import { landingNavbarProps } from '../../../app/publicNavbar';
import { LandingScreen } from './LandingScreen';

const sectionTone = (section) => section.className.match(/landing-(hero|edge|workspace|journey|final)\b/)?.[1];

function useScrollBackdrop(backdropRef) {
  useEffect(() => {
    const backdrop = backdropRef.current;
    if (!backdrop) return undefined;
    const cleanups = [];

    if (!window.matchMedia?.('(prefers-reduced-motion: reduce)').matches) {
      let frame = 0;
      const paint = () => {
        frame = 0;
        const scrollable = document.documentElement.scrollHeight - window.innerHeight;
        backdrop.style.setProperty('--landing-scroll', scrollable > 0 ? Math.min(1, window.scrollY / scrollable).toFixed(4) : '0');
      };
      const schedule = () => { if (!frame) frame = window.requestAnimationFrame(paint); };
      paint();
      window.addEventListener('scroll', schedule, { passive: true });
      window.addEventListener('resize', schedule);
      cleanups.push(() => {
        window.cancelAnimationFrame(frame);
        window.removeEventListener('scroll', schedule);
        window.removeEventListener('resize', schedule);
      });
    }

    if ('IntersectionObserver' in window) {
      const observer = new IntersectionObserver((entries) => {
        const active = entries.find((entry) => entry.isIntersecting);
        const tone = active && sectionTone(active.target);
        if (tone) backdrop.dataset.tone = tone;
      }, { rootMargin: '-45% 0px -45% 0px' });
      document.querySelectorAll('.landing-content > section').forEach((section) => observer.observe(section));
      cleanups.push(() => observer.disconnect());
    }

    return () => cleanups.forEach((cleanup) => cleanup());
  }, [backdropRef]);
}

export function LandingPage() {
  const [pastHero, setPastHero] = useState(false);
  const backdropRef = useRef(null);
  useScrollBackdrop(backdropRef);
  useEffect(() => {
    const hero = document.getElementById('landing-hero');
    if (!hero || !('IntersectionObserver' in window)) return undefined;
    const observer = new IntersectionObserver(([entry]) => setPastHero(!entry.isIntersecting), { threshold: 0 });
    observer.observe(hero);
    return () => observer.disconnect();
  }, []);
  return <SiteShell navbarProps={landingNavbarProps} className={`landing-page${pastHero ? ' is-past-hero' : ''}`}>
    <div ref={backdropRef} className="landing-backdrop" data-tone="hero" aria-hidden="true">
      <span className="landing-glow landing-glow-warm" />
      <span className="landing-glow landing-glow-cool" />
      <span className="landing-glow landing-glow-teal" />
    </div>
    <LandingScreen />
  </SiteShell>;
}
