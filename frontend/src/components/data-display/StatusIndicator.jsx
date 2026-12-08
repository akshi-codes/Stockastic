import { CheckCircle2, CircleAlert, Clock3, Info, XCircle } from 'lucide-react';
import { cn } from '@/lib/utils';
const styles = { success: ['var(--color-positive)', CheckCircle2], warning: ['var(--color-warning)', CircleAlert], error: ['var(--color-negative)', XCircle], pending: ['var(--color-text-muted)', Clock3], info: ['var(--color-data-blue)', Info] };
export function StatusIndicator({ status = 'info', label, className }) { const [color, Icon] = styles[status] || styles.info; return <span className={cn('inline-flex items-center gap-1.5 text-sm', className)} style={{ color }}><Icon className="size-4" aria-hidden="true" />{label && <span>{label}</span>}</span>; }
