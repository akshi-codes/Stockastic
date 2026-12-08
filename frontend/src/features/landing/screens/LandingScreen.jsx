import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import { RepresentativePortfolio } from '../components/RepresentativePortfolio';
import { PlatformWorkspace } from '../components/PlatformWorkspace';

const asset = (name) => `/assets/icons/${name}.svg`;
const metrics = [
  ['Daily volume', '$4.8B', 'Representative scale'],
  ['Active traders', '218K', 'Representative community'],
  ['Global markets', '80+', 'Representative coverage'],
  ['Execution speed', '0.18s', 'Representative timing'],
];
const edge = [
  ['Low spreads', 'See the cost of a decision before you make it.', 'trending-up'],
  ['Fast execution', 'A focused flow built for decisive moments.', 'time'],
  ['Secure funds', 'Account controls that keep important actions deliberate.', 'lock'],
  ['Advanced charting', 'Read the context around a move, not just the price.', 'chart-bar-x'],
];
const steps = [
  ['Explore markets', 'Find a stock worth understanding.'],
  ['Create account', 'Set up your workspace.'],
  ['Verify identity', 'Complete the identity flow.'],
  ['Fund account', 'Prepare your account at your pace.'],
  ['Start trading', 'Act from a clearer point of view.'],
];
const trust = [
  ['Identity checks', 'Know what is needed as you set up your account.', 'checkmark'],
  ['Deliberate actions', 'Review the details before you move ahead.', 'lock'],
  ['Clear status', 'See where you stand in each workflow.', 'software-security'],
];

function Eyebrow({ children }) { return <p className="landing-eyebrow">{children}</p>; }
function SectionHeading({ id, eyebrow, lead, accent, copy }) {
  return <div className="landing-section-heading" data-reveal>
    <Eyebrow>{eyebrow}</Eyebrow><h2 id={id}>{lead}<span>{accent}</span></h2><p>{copy}</p>
  </div>;
}
function useLandingReveals() {
  useEffect(() => {
    const items = document.querySelectorAll('.landing-content [data-reveal]');
    if (!('IntersectionObserver' in window) || window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      items.forEach((item) => item.classList.add('is-visible'));
      return undefined;
    }
    const observer = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.12 });
    items.forEach((item) => observer.observe(item));
    return () => observer.disconnect();
  }, []);
}
export function LandingScreen() {
  useLandingReveals();
  return <main className="landing-content" id="main-content">
    <section className="landing-hero" id="landing-hero" aria-labelledby="landing-title"><div className="landing-container landing-hero-grid">
      <div className="landing-hero-copy"><Eyebrow>PREMIUM BROKERAGE, MADE CLEAR</Eyebrow><h1 id="landing-title">Trade with{'\u00a0'}a <span>clearer edge.</span></h1><p className="landing-hero-intro">Research markets, manage risk, and move with conviction when opportunity appears.</p>
        <div className="landing-actions"><Link className="landing-button landing-button-primary" to="/identity/register">Start trading <img src={asset('arrow-right')} alt="" aria-hidden="true" /></Link><Link className="landing-button landing-button-outline" to="/market/discovery">Explore markets</Link></div>
      </div><RepresentativePortfolio />
    </div></section>

    <section className="landing-section landing-edge" aria-labelledby="edge-title"><div className="landing-container">
      <SectionHeading id="edge-title" eyebrow="THE STOCKASTIC EDGE" lead="Details make " accent="confidence possible." copy="Clear signals and thoughtful tools help you move from first idea to final review with intention." />
      <div className="landing-metrics" data-reveal>{metrics.map(([label, value, note]) => <div key={label}><span>{label}</span><strong>{value}</strong><small>{note}</small></div>)}</div>
      <p className="landing-disclaimer" data-reveal>Illustrative product metrics, not live operating statistics.</p>
      <div className="landing-edge-grid" data-reveal>{edge.map(([title, copy, icon], index) => <article key={title} className={`landing-edge-card landing-edge-card-${index + 1}`}><div className="landing-edge-icon"><img src={asset(icon)} alt="" aria-hidden="true" /></div><div><h3>{title}</h3><p>{copy}</p></div></article>)}</div>
    </div></section>

    <section className="landing-section landing-workspace" aria-labelledby="workspace-title"><div className="landing-container"><SectionHeading id="workspace-title" eyebrow="ONE WORKSPACE" lead="The market, in your " accent="preferred point of view." copy="Choose the perspective that meets the moment. The essentials remain familiar wherever you work." /><PlatformWorkspace /></div></section>

    <section className="landing-section landing-journey" aria-labelledby="journey-title"><div className="landing-container"><SectionHeading id="journey-title" eyebrow="YOUR JOURNEY" lead="A clear route from " accent="curiosity to conviction." copy="Five deliberate steps, with room to understand every decision." />
      <ol className="landing-steps" data-reveal>{steps.map(([title, copy], index) => <li key={title}><span className="landing-step-number">{String(index + 1).padStart(2, '0')}</span><div><h3>{title}</h3><p>{copy}</p></div></li>)}</ol>
    </div></section>

    <section className="landing-section landing-final" aria-labelledby="final-title"><div className="landing-container">
      <div className="landing-final-grid"><div data-reveal><Eyebrow>YOUR NEXT MOVE</Eyebrow><h2 id="final-title">Trade with a <span>clearer point of view.</span></h2><p>Create a workspace that helps you see more, decide better, and keep your long-term plan in view.</p><Link className="landing-button landing-button-primary" to="/identity/register">Create account <img src={asset('arrow-right')} alt="" aria-hidden="true" /></Link></div><div className="landing-final-art" aria-hidden="true"><img src="/assets/illustrations/dots-pattern-over-dark-bg.svg" alt="" /></div></div>
      <div className="landing-trust-points" data-reveal>{trust.map(([title, copy, icon]) => <article key={title}><img src={asset(icon)} alt="" aria-hidden="true" /><div><h3>{title}</h3><p>{copy}</p></div></article>)}</div>
    </div></section>
  </main>;
}
