import { useState } from 'react';
import { Check, Copy } from 'lucide-react';
import { IconButton } from '@/components/ui/icon-button';
export function CopyButton({ value, label = 'Copy to clipboard', copiedLabel = 'Copied', onCopy, ...props }) { const [copied, setCopied] = useState(false); const copy = async () => { await navigator.clipboard?.writeText(String(value)); setCopied(true); onCopy?.(value); setTimeout(() => setCopied(false), 1500); }; return <IconButton label={copied ? copiedLabel : label} variant="ghost" onClick={copy} {...props}>{copied ? <Check className="size-4" /> : <Copy className="size-4" />}</IconButton>; }
