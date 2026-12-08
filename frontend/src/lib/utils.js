import { clsx } from 'clsx';
import { twMerge } from 'tailwind-merge';

export function cn(...inputs) {
  return twMerge(clsx(inputs));
}

let accessibilityId = 0;
export function createAccessibilityId(prefix = 'stockastic') {
  accessibilityId += 1;
  return `${prefix}-${accessibilityId}`;
}

export function clamp(value, minimum, maximum) {
  return Math.min(Math.max(value, minimum), maximum);
}
