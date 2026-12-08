import { describe, expect, it } from 'vitest';
import { renderToStaticMarkup } from 'react-dom/server';
import { SearchSuggestions } from '../../src/components/layout/Navbar';
import { marketStockDiscoverySuccess } from '../fixtures/marketStockDiscoveryFixtures';

const renderSuggestions = (state, suggestions = []) => renderToStaticMarkup(
  <SearchSuggestions id="test-stock-suggestions" state={state} suggestions={suggestions} activeSuggestion={0} onSelect={() => {}} onRetry={() => {}} />,
);

describe('navbar stock suggestions', () => {
  it('shows Gateway stock matches as selectable options', () => {
    const html = renderSuggestions('ready', marketStockDiscoverySuccess.items);
    expect(html).toContain('role="listbox"');
    expect(html).toContain('role="option"');
    expect(html).toContain('aria-selected="true"');
    expect(html).toContain('RELIANCE');
    expect(html).toContain('Reliance Industries Ltd.');
  });

  it('keeps the dropdown informative during loading, empty, and error states', () => {
    expect(renderSuggestions('loading')).toContain('Searching stocks');
    expect(renderSuggestions('empty')).toContain('No matching stocks found.');
    const error = renderSuggestions('error');
    expect(error).toContain('Stock suggestions are unavailable right now.');
    expect(error).toContain('Try again');
  });
});
