export function ResponsiveLayout({ children, as: Element = 'div', className = '' }) { return <Element className={`responsive-layout ${className}`.trim()}>{children}</Element>; }
