import { Link, useLocation, useNavigate } from 'react-router-dom';
import { useEffect, useId, useRef, useState } from 'react';
import { BrandLogo } from './BrandLogo';

const defaultLinks = Object.freeze([
  { label: 'Markets', to: '/market/discovery' },
  { label: 'Portfolio', to: '/portfolio' },
  { label: 'Orders', to: '/trading/orders' },
]);

export function SearchSuggestions({ id, state, suggestions, activeSuggestion, onSelect, onRetry }) {
  return <div id={id} className="site-navbar-suggestions" role={state === 'ready' ? 'listbox' : undefined} aria-label={state === 'ready' ? 'Matching stocks' : undefined}>
    {state === 'ready' && suggestions.map((suggestion, index) => <button id={`${id}-option-${index}`} type="button" role="option" aria-selected={activeSuggestion === index} key={suggestion.stockId || suggestion.symbol} onMouseDown={(event) => event.preventDefault()} onClick={() => onSelect(suggestion)}><strong>{suggestion.symbol}</strong><span>{suggestion.name}</span><small>{suggestion.exchange || suggestion.market}</small></button>)}
    {state === 'loading' && <p className="site-navbar-suggestion-message" role="status">Searching stocks…</p>}
    {state === 'empty' && <p className="site-navbar-suggestion-message" role="status">No matching stocks found.</p>}
    {state === 'error' && <div className="site-navbar-suggestion-message" role="status"><p>Stock suggestions are unavailable right now.</p><button type="button" onClick={onRetry}>Try again</button></div>}
  </div>;
}

export function Navbar({
  links = defaultLinks,
  brandHref = '/',
  search,
  secondaryAction = { label: 'Log in', to: '/sign-in' },
  primaryAction = { label: 'Start trading', to: '/trading/orders' },
  buttonAction = null,
  className = '',
}) {
  const location = useLocation();
  const navigate = useNavigate();
  const actionDescriptionId = useId();
  const [searchValue, setSearchValue] = useState('');
  const [suggestions, setSuggestions] = useState([]);
  const [suggestionsOpen, setSuggestionsOpen] = useState(false);
  const [suggestionState, setSuggestionState] = useState('idle');
  const [activeSuggestion, setActiveSuggestion] = useState(-1);
  const [retryCount, setRetryCount] = useState(0);
  const requestId = useRef(0);
  const searchInputId = search?.id || 'site-navbar-search-input';
  const suggestionListId = `${searchInputId}-suggestions`;
  const query = searchValue.trim();
  const popupOpen = Boolean(search?.suggest && suggestionsOpen && query.length >= 2);
  const activeLinkIndex = links.findIndex(({ to }) => location.pathname === to || location.pathname.startsWith(`${to}/`));
  useEffect(() => {
    const currentRequest = ++requestId.current;
    if (!search?.suggest || query.length < 2) {
      setSuggestions([]);
      setSuggestionState('idle');
      setActiveSuggestion(-1);
      return undefined;
    }
    setSuggestions([]);
    setActiveSuggestion(-1);
    setSuggestionState('loading');
    const timer = setTimeout(async () => {
      try {
        const response = await search.suggest(query);
        if (currentRequest !== requestId.current) return;
        const matches = Array.isArray(response?.items) ? response.items.slice(0, 6) : [];
        setSuggestions(matches);
        setSuggestionState(matches.length > 0 ? 'ready' : 'empty');
      } catch {
        if (currentRequest !== requestId.current) return;
        setSuggestions([]);
        setSuggestionState('error');
      }
    }, 250);
    return () => {
      clearTimeout(timer);
      requestId.current += 1;
    };
  }, [search, query, retryCount]);
  const submitSearch = (event) => {
    event.preventDefault();
    if (!search?.to) return;
    if (suggestionState === 'ready' && activeSuggestion >= 0 && suggestions[activeSuggestion]) {
      selectSuggestion(suggestions[activeSuggestion]);
      return;
    }
    setSuggestionsOpen(false);
    navigate(search.to, { state: { searchQuery: query } });
  };
  const selectSuggestion = (suggestion) => {
    const query = suggestion.symbol || suggestion.name || '';
    setSearchValue(query);
    setSuggestionsOpen(false);
    navigate(search.to, { state: { searchQuery: query } });
  };
  const handleSearchKeyDown = (event) => {
    if (event.key === 'Escape') {
      setSuggestionsOpen(false);
      setActiveSuggestion(-1);
      return;
    }
    if (suggestionState !== 'ready' || suggestions.length === 0) return;
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      setSuggestionsOpen(true);
      setActiveSuggestion((index) => (index + 1) % suggestions.length);
    } else if (event.key === 'ArrowUp') {
      event.preventDefault();
      setSuggestionsOpen(true);
      setActiveSuggestion((index) => (index <= 0 ? suggestions.length - 1 : index - 1));
    }
  };
  return <header className={`site-navbar${search ? ' has-search' : ''}${className ? ` ${className}` : ''}`}>
    <div className="site-navbar-inner">
      {brandHref ? <Link className="site-brand" to={brandHref} aria-label="Stockastic home">
        <BrandLogo />
      </Link> : <span className="site-brand">
        <BrandLogo />
      </span>}
      {links.length > 0 && <nav className="site-navbar-links" aria-label="Primary navigation">
        {links.map(({ label, to }, index) => <Link key={label} to={to} className={index === activeLinkIndex ? 'is-active' : undefined} aria-current={index === activeLinkIndex && location.pathname === to ? 'page' : undefined}>{label}</Link>)}
      </nav>}
      {search && <form className="site-navbar-search-wrapper" onSubmit={submitSearch} role="search" onBlur={(event) => { if (!event.currentTarget.contains(event.relatedTarget)) setSuggestionsOpen(false); }}>
        <div className="site-navbar-search">
        <img src="/assets/icons/search.svg" alt="" aria-hidden="true" />
        <label className="sr-only" htmlFor={searchInputId}>Search stocks</label>
        <input id={searchInputId} value={searchValue} role={search?.suggest ? 'combobox' : undefined} aria-autocomplete={search?.suggest ? 'list' : undefined} aria-expanded={search?.suggest ? popupOpen : undefined} aria-controls={popupOpen ? suggestionListId : undefined} aria-activedescendant={popupOpen && activeSuggestion >= 0 ? `${suggestionListId}-option-${activeSuggestion}` : undefined} onFocus={() => query.length >= 2 && setSuggestionsOpen(true)} onChange={(event) => { setSearchValue(event.target.value); setSuggestionsOpen(event.target.value.trim().length >= 2); }} onKeyDown={handleSearchKeyDown} placeholder={search.placeholder || 'Search stocks...'} autoComplete="off" />
        <kbd>Enter</kbd>
        </div>
        {popupOpen && <SearchSuggestions id={suggestionListId} state={suggestionState} suggestions={suggestions} activeSuggestion={activeSuggestion} onSelect={selectSuggestion} onRetry={() => setRetryCount((count) => count + 1)} />}
      </form>}
      {(secondaryAction || primaryAction || buttonAction) && <div className="site-navbar-actions">
        {secondaryAction && <Link className="site-navbar-login" to={secondaryAction.to}>{secondaryAction.label}</Link>}
        {primaryAction && <Link className="site-navbar-primary" to={primaryAction.to}>{primaryAction.label}</Link>}
        {buttonAction && <>
          <button type="button" className="site-navbar-login" onClick={buttonAction.onClick} aria-describedby={buttonAction.description ? actionDescriptionId : undefined}>{buttonAction.label}</button>
          {buttonAction.description && <span id={actionDescriptionId} className="sr-only">{buttonAction.description}</span>}
        </>}
      </div>}
    </div>
  </header>;
}
