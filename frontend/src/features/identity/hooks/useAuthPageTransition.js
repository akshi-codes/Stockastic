import { flushSync } from 'react-dom';
import { useNavigate } from 'react-router-dom';
import '../authTransition.css';

// Keep native link behavior for new tabs, small screens, and reduced motion.
export function useAuthPageTransition(to) {
  const navigate = useNavigate();

  return (event) => {
    if (event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey
      || event.shiftKey || event.altKey || !globalThis.document?.startViewTransition
      || !globalThis.matchMedia('(min-width: 1024px) and (prefers-reduced-motion: no-preference)').matches) return;

    event.preventDefault();
    const transition = globalThis.document.startViewTransition(() => {
      flushSync(() => navigate(to));
    });
    // A skipped visual transition must not interrupt route navigation.
    transition.ready.catch(() => {});
  };
}
