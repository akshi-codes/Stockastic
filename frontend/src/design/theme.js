export const breakpoints = Object.freeze({ mobile: '320px', tablet: '768px', desktop: '1024px' });
export const mediaQueries = Object.freeze({ mobile: '(max-width: 767px)', tablet: '(min-width: 768px) and (max-width: 1023px)', desktop: '(min-width: 1024px)' });
export const theme = Object.freeze({
  brandColors: {
    redOrange: 'var(--color-brand-red-orange)', solidBlue: 'var(--color-brand-solid-blue)', white: 'var(--color-brand-white)',
    solidBlue90: 'var(--color-solid-blue-90)', solidBlue80: 'var(--color-solid-blue-80)', solidBlue70: 'var(--color-solid-blue-70)',
    solidBlue60: 'var(--color-solid-blue-60)', solidBlue50: 'var(--color-solid-blue-50)', solidBlue40: 'var(--color-solid-blue-40)',
    solidBlue30: 'var(--color-solid-blue-30)', solidBlue20: 'var(--color-solid-blue-20)', solidBlue10: 'var(--color-solid-blue-10)',
    positive: 'var(--color-positive)', warning: 'var(--color-warning)', negative: 'var(--color-negative)',
    positiveDark: 'var(--color-positive-dark)', warningDark: 'var(--color-warning-dark)', negativeDark: 'var(--color-negative-dark)',
  },
  colors: {
    background: 'var(--color-surface-subtle)', surface: 'var(--color-surface-base)', inverseSurface: 'var(--color-surface-inverse)',
    text: 'var(--color-text-primary)', secondaryText: 'var(--color-text-secondary)', muted: 'var(--color-text-muted)',
    primary: 'var(--color-brand-solid-blue)', accent: 'var(--color-brand-red-orange)', danger: 'var(--color-negative)',
    success: 'var(--color-positive)', warning: 'var(--color-warning)', border: 'var(--color-border-subtle)', focus: 'var(--color-focus-ring)',
  },
  dataColors: {
    blue: 'var(--color-data-blue)', orange: 'var(--color-data-orange)', yellow: 'var(--color-data-yellow)',
    green: 'var(--color-data-green)', violet: 'var(--color-data-violet)', grassGreen: 'var(--color-data-grass-green)',
    avocado: 'var(--color-data-avocado)', jeans: 'var(--color-data-jeans)', teal: 'var(--color-data-teal)',
  },
  illustrationColors: {
    darkGrey: 'var(--color-illustration-dark-grey)', mediumBlue: 'var(--color-illustration-medium-blue)',
    brightGrey: 'var(--color-illustration-bright-grey)', brightBlue: 'var(--color-illustration-bright-blue)',
  },
  spacing: { xs: 'var(--space-1)', sm: 'var(--space-2)', md: 'var(--space-4)', lg: 'var(--space-6)', xl: 'var(--space-8)' },
  radii: { sm: 'var(--radius-sm)', md: 'var(--radius-md)', lg: 'var(--radius-lg)', xl: 'var(--radius-xl)', full: 'var(--radius-full)' },
  typography: { family: 'var(--font-family)', display: 'var(--font-size-display)', headline: 'var(--font-size-headline)', body: 'var(--font-size-body)', label: 'var(--font-size-label)', caption: 'var(--font-size-caption)' },
  shadows: { sm: 'var(--shadow-sm)', md: 'var(--shadow-md)', lg: 'var(--shadow-lg)' },
  breakpoints,
});
