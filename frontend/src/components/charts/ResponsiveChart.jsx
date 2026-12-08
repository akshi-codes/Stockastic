import { ResponsiveContainer } from 'recharts';
import { cn } from '@/lib/utils';
export function ResponsiveChart({ children, height = 280, className }) { return <div className={cn('w-full', className)} style={{ height }}><ResponsiveContainer width="100%" height="100%">{children}</ResponsiveContainer></div>; }
