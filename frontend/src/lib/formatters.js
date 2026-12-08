import { toFiniteNumber } from './numberUtils';

export const formatNumber = (value, options = {}) => new Intl.NumberFormat('en-IN', { maximumFractionDigits: 2, ...options }).format(toFiniteNumber(value));
export const formatCurrency = (value, currency = 'INR', options = {}) => new Intl.NumberFormat('en-IN', { style: 'currency', currency, maximumFractionDigits: 2, ...options }).format(toFiniteNumber(value));
export const formatPercentage = (value, options = {}) => new Intl.NumberFormat('en-IN', { style: 'percent', maximumFractionDigits: 2, ...options }).format(toFiniteNumber(value));
export const formatCompactNumber = (value, options = {}) => new Intl.NumberFormat('en-IN', { notation: 'compact', maximumFractionDigits: 1, ...options }).format(toFiniteNumber(value));
