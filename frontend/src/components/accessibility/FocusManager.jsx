import { useEffect } from 'react';
export function FocusManager({ target }) { useEffect(() => { if (target) document.getElementById(target)?.focus(); }, [target]); return null; }
