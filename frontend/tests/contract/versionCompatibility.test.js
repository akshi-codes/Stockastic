import { describe, expect, it } from 'vitest';
import { capabilityRegistry } from '../../src/api/capabilityRegistry';
describe('version compatibility', () => {
  it('records a current version and compatibility window for every capability', () => capabilityRegistry.forEach((entry) => {
    expect(entry.contractVersion).toMatch(/^v\d+$/);
    expect(entry.version).toBe(entry.contractVersion);
    expect(entry.compatibilityWindow).toContain(entry.contractVersion);
  }));
  it('declares a replacement path field for every mapping', () => capabilityRegistry.forEach((entry) => {
    expect(Object.prototype.hasOwnProperty.call(entry, 'replacementPath')).toBe(true);
    expect(entry.replacementPath === null || /^\/api\/v\d+\//.test(entry.replacementPath)).toBe(true);
  }));
  it('keeps compatibility metadata tied to one owning domain', () => capabilityRegistry.forEach((entry) => {
    expect(entry.domainOwner).toBe(entry.owner);
      expect(entry.gatewayPath).toMatch(/^\/api\/v1\/(identity|market|trading|portfolio|admin)(\/|$)/);
    expect(entry.errorBehavior).toContain('correlation');
  }));
});
