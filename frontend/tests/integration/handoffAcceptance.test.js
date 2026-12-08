import { describe, expect, it } from 'vitest';
import { HANDOFF_DOMAINS, HANDOFF_FIELDS, REQUIRED_HANDOFF_DETAILS, validateHandoff, validateHandoffSet } from '../../src/integration/handoffSchema';

const completeHandoff = (domain) => Object.fromEntries([
  ['domain', domain], ['owner', `${domain} service team`], ['journeys', ['read journey']],
  ['runInstructions', 'Run the fixture app through the Gateway.'], ['fixtures', ['fixture-standard']],
  ['gatewayMappings', ['/api/v1/example/resource (v1)']], ['stateCoverage', ['loading', 'success', 'failure']],
  ['evidence', ['automated contract test']], ['limitations', ['Final schema remains service-owned.']],
  ...REQUIRED_HANDOFF_DETAILS.map((field) => [field, field === 'runCommand' ? 'npm run dev' : ['documented']]),
]);

describe('handoff acceptance', () => {
  it('requires all four domain handoffs and required fields', () => {
    expect(HANDOFF_DOMAINS).toHaveLength(4);
    expect(HANDOFF_FIELDS).toContain('evidence');
  });
  it('rejects an incomplete handoff with actionable missing fields', () => {
    const result = validateHandoff({ domain: 'Identity', owner: 'Identity service team' });
    expect(result.valid).toBe(false);
    expect(result.missing).toEqual(expect.arrayContaining(['runInstructions', 'gatewayMappings', 'contact']));
  });
  it('accepts exactly the four complete domain packages', () => expect(validateHandoffSet(HANDOFF_DOMAINS.map(completeHandoff)).valid).toBe(true));
  it('marks a missing demo as a gate blocker', () => {
    const result = validateHandoffSet(HANDOFF_DOMAINS.slice(0, 3).map(completeHandoff));
    expect(result.valid).toBe(false);
    expect(result.missingDomains).toEqual(['Portfolio']);
  });
});
