import { useState } from 'react';
import { Link } from 'react-router-dom';

const platforms = [
  { id: 'desktop', title: 'Desktop platform', headline: 'More context. Less noise.', copy: 'Bring your watchlist, market signals, and portfolio perspective into one deliberate view.', icon: 'desktop' },
  { id: 'web', title: 'Web trader', headline: 'Pick up where you left off.', copy: 'Explore supported stocks from a clear browser workspace.', icon: 'globe' },
  { id: 'mobile', title: 'Mobile app', headline: 'Your market lens, in hand.', copy: 'Keep the essentials close when you are away from your desk.', icon: 'mobile' },
];

export function PlatformWorkspace() {
  const [active, setActive] = useState(0);
  const onTabKeyDown = (event, index) => {
    let next = index;
    if (event.key === 'ArrowRight' || event.key === 'ArrowDown') next = (index + 1) % platforms.length;
    else if (event.key === 'ArrowLeft' || event.key === 'ArrowUp') next = (index + platforms.length - 1) % platforms.length;
    else if (event.key === 'Home') next = 0;
    else if (event.key === 'End') next = platforms.length - 1;
    else return;
    event.preventDefault();
    setActive(next);
    document.getElementById(`landing-tab-${platforms[next].id}`)?.focus();
  };
  return <div className="landing-platforms" data-reveal>
    <div className="landing-platform-tabs" role="tablist" aria-label="Explore Stockastic platforms">
      {platforms.map((item, index) => <button id={`landing-tab-${item.id}`} key={item.id} type="button" role="tab" tabIndex={active === index ? 0 : -1} aria-selected={active === index} aria-controls={`landing-panel-${item.id}`} className={`landing-platform-tab landing-platform-tab-${item.id}${active === index ? ' is-active' : ''}`} onClick={() => setActive(index)} onKeyDown={(event) => onTabKeyDown(event, index)}>
        <img src={`/assets/icons/${item.icon}.svg`} alt="" aria-hidden="true" /><span>{item.title}</span><strong>{item.headline}</strong><small>{item.copy}</small>
      </button>)}
    </div>
    <div className="landing-platform-stage">
      {platforms.map((item, index) => <div id={`landing-panel-${item.id}`} key={item.id} role="tabpanel" aria-labelledby={`landing-tab-${item.id}`} aria-hidden={active !== index} className={`landing-platform-panel landing-platform-panel-${item.id}${active === index ? ' is-active' : ''}`}>
        <div className="landing-platform-panel-copy"><span>Representative product view</span><h3>{item.headline}</h3><p>{item.copy}</p><Link tabIndex={active === index ? 0 : -1} to="/market/discovery">Explore supported stocks <img src="/assets/icons/arrow-right.svg" alt="" aria-hidden="true" /></Link></div>
        <div className="landing-platform-panel-visual" aria-hidden="true"><div className="landing-platform-ui-top"><span>STOCKASTIC</span><span>MARKETS&nbsp;&nbsp; PORTFOLIO</span></div><div className="landing-platform-ui-content"><div><small>Market overview</small><strong>Make room for clarity.</strong><span>Research supported stocks in one place.</span></div><div className="landing-platform-ui-bars"><i /><i /><i /><i /><i /><i /><i /></div></div></div>
      </div>)}
    </div>
  </div>;
}
