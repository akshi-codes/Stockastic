import { describe, expect, it } from 'vitest';
import tokenCases from '../../../contracts/platform/fixtures/plat-009/service-token-claims.json';
import boundaryCases from '../../../contracts/platform/fixtures/plat-009/internal-boundary-cases.json';
import compatibilityCases from '../../../contracts/platform/fixtures/plat-009/compatibility-scenarios.json';
import deliveryFixture from '../../../contracts/platform/fixtures/plat-009/delivery-envelope-v1.json';

describe('PLAT-009 shared boundary fixtures', () => {
  it('keeps token cases non-sensitive and distinguishes accepted from rejected claims', () => {
    expect(tokenCases.cases).toHaveLength(6);
    expect(tokenCases.cases.filter(({ expected }) => expected === 'accepted')).toHaveLength(1);
    expect(JSON.stringify(tokenCases)).not.toMatch(/secret|token-value|authorization/i);
  });

  it('requires propagated context and classifies expired work as terminal', () => {
    expect(boundaryCases.requiredHeaders).toEqual([
      'X-Internal-Service-Token',
      'X-Correlation-Id',
      'X-Deadline-At',
      'Contract-Version',
    ]);
    expect(boundaryCases.cases.find(({ id }) => id === 'expired-deadline').expected)
      .toBe('rejected-terminal');
    expect(boundaryCases.redactedFields).toContain('authorization');
  });

  it('allows additive compatibility only and keeps future consumers excluded', () => {
    expect(compatibilityCases.cases.find(({ id }) => id === 'additive-optional-response-field').expected)
      .toBe('compatible');
    expect(compatibilityCases.cases.find(({ id }) => id === 'remove-response-field').expected)
      .toBe('breaking');
    expect(deliveryFixture.testOnlyConsumerHarness.excludedProductionConsumers)
      .toEqual(['notification-service', 'market-ai-service']);
  });
});
