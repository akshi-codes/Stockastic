export const HANDOFF_DOMAINS = Object.freeze(['Identity', 'Market Data', 'Trading', 'Portfolio']);
export const HANDOFF_FIELDS = Object.freeze(['domain', 'owner', 'journeys', 'runInstructions', 'fixtures', 'gatewayMappings', 'stateCoverage', 'evidence', 'limitations']);
export const REQUIRED_HANDOFF_DETAILS = Object.freeze(['prerequisites', 'runCommand', 'requestResponseExamples', 'authBehavior', 'screenshots', 'automatedResults', 'accessibilityEvidence', 'responsiveEvidence', 'contact']);

const hasContent = (value) => {
  if (Array.isArray(value)) return value.length > 0;
  if (value && typeof value === 'object') return Object.keys(value).length > 0;
  return typeof value === 'string' ? value.trim().length > 0 : Boolean(value);
};

export function validateHandoff(handoff) {
  const missing = [...HANDOFF_FIELDS, ...REQUIRED_HANDOFF_DETAILS].filter((field) => !hasContent(handoff?.[field]));
  if (!HANDOFF_DOMAINS.includes(handoff?.domain)) missing.push('domain');
  return { valid: missing.length === 0, missing: [...new Set(missing)] };
}

export function validateHandoffSet(handoffs) {
  const byDomain = new Map((handoffs ?? []).map((handoff) => [handoff?.domain, handoff]));
  const missingDomains = HANDOFF_DOMAINS.filter((domain) => !byDomain.has(domain));
  const invalid = HANDOFF_DOMAINS.flatMap((domain) => {
    const result = validateHandoff(byDomain.get(domain));
    return result.valid ? [] : [{ domain, missing: result.missing }];
  });
  return { valid: missingDomains.length === 0 && invalid.length === 0, missingDomains, invalid };
}
