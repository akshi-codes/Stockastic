import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { MemoryRouter } from 'react-router-dom';
import { LandingScreen } from '../../src/features/landing/screens/LandingScreen';

const renderLanding = () => renderToStaticMarkup(<MemoryRouter><LandingScreen /></MemoryRouter>);

describe('Stockastic landing page', () => {
  it('renders the representative portfolio and a five-step journey with labelled sections', () => {
    const html = renderLanding();
    expect(html).toMatch(/Trade with(\u00a0|&nbsp;)a /);
    expect(html).toContain('Sample view');
    expect(html).toContain('Illustrative product metrics, not live operating statistics.');
    expect((html.match(/class="landing-step-number"/g) || [])).toHaveLength(5);
    for (const id of ['landing-title', 'edge-title', 'workspace-title', 'journey-title', 'final-title']) {
      expect(html).toContain(`id="${id}"`);
      expect(html).toContain(`aria-labelledby="${id}"`);
    }
  });

  it('starts with a keyboard-reachable platform tab and keeps inactive panels out of the accessibility tree', () => {
    const html = renderLanding();
    expect(html).toContain('role="tablist"');
    expect(html).toContain('aria-selected="true"');
    expect(html).toContain('aria-selected="false"');
    expect(html).toContain('aria-hidden="true"');
    expect(html).toContain('tabindex="-1"');
  });
});
