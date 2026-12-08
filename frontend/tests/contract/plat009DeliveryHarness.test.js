import { describe, expect, it } from 'vitest';
import deliveryFixture from '../../../contracts/platform/fixtures/plat-009/delivery-envelope-v1.json';
import deliveryScenarios from '../../../contracts/platform/fixtures/plat-009/delivery-scenarios.json';

const HARNESS_IDENTITY = deliveryFixture.testOnlyConsumerHarness.harnessIdentity;
const APPROVED_EVENT_TYPE = 'MARKET_5M_CANDLE_CLOSED';
const APPROVED_SOURCE = 'market-data-service';
const APPROVED_SCHEMA_VERSION = 1;

function createEnvelope(overrides = {}) {
  return {
    contractVersion: deliveryFixture.contractVersion,
    eventId: 'event-plat-009-001',
    eventType: APPROVED_EVENT_TYPE,
    source: APPROVED_SOURCE,
    destination: HARNESS_IDENTITY,
    schemaVersion: APPROVED_SCHEMA_VERSION,
    occurrenceTime: '2026-09-17T00:00:00Z',
    correlationId: 'corr-plat-009-001',
    deliveryStatus: 'pending',
    attemptMetadata: { attempt: 1, maximumAttempts: deliveryFixture.deliveryPolicy.maximumAttempts },
    payload: { fixtureOnly: true },
    ...overrides,
  };
}

function nonRetryableError(message) {
  const error = new Error(message);
  error.classification = 'non-retryable';
  return error;
}

function createHarness() {
  const processedIdentities = new Set();
  const observableEffects = [];

  function deliver({ routeConsumer = HARNESS_IDENTITY, envelope, replay = false }) {
    const missingFields = deliveryFixture.requiredFields.filter((field) => (
      envelope[field] === undefined || envelope[field] === null
    ));

    if (missingFields.length > 0) {
      throw nonRetryableError(`Missing DeliveryEnvelopeV1 fields: ${missingFields.join(', ')}`);
    }

    if (envelope.contractVersion !== deliveryFixture.contractVersion) {
      throw nonRetryableError('The DeliveryEnvelopeV1 contract version is unsupported');
    }

    if (routeConsumer !== HARNESS_IDENTITY) {
      throw nonRetryableError('The route consumer does not match the receiving test harness');
    }

    if (envelope.destination !== HARNESS_IDENTITY) {
      throw nonRetryableError('The envelope destination does not match the receiving test harness');
    }

    if (routeConsumer !== envelope.destination) {
      throw nonRetryableError('The route consumer and envelope destination disagree');
    }

    if (envelope.eventType !== APPROVED_EVENT_TYPE) {
      throw nonRetryableError('The event type is not approved by the owning service contract');
    }

    if (envelope.source !== APPROVED_SOURCE) {
      throw nonRetryableError('The event source is not approved by the owning service contract');
    }

    if (envelope.schemaVersion !== APPROVED_SCHEMA_VERSION) {
      throw nonRetryableError('The event schema version is unsupported');
    }

    if (typeof envelope.payload !== 'object' || envelope.payload === null) {
      throw nonRetryableError('The event payload is invalid');
    }

    const identity = `${envelope.eventId}:${envelope.schemaVersion}`;
    const duplicate = processedIdentities.has(identity);

    if (!duplicate) {
      processedIdentities.add(identity);
      observableEffects.push({ identity, replay });
    }

    return {
      eventId: envelope.eventId,
      schemaVersion: envelope.schemaVersion,
      correlationId: envelope.correlationId,
      acceptedAtUtc: '2026-09-17T00:00:00Z',
      deliveryStatus: duplicate ? 'duplicate' : 'accepted',
    };
  }

  return { deliver, observableEffects };
}

function expectNonRetryable(action) {
  try {
    action();
    throw new Error('Expected the harness to reject the delivery');
  } catch (error) {
    expect(error.classification).toBe('non-retryable');
  }
}

describe('PLAT-009 deterministic test-only consumer harness', () => {
  it('is enabled as a test harness and never a production consumer', () => {
    expect(deliveryFixture.testOnlyConsumerHarness.enabled).toBe(true);
    expect(deliveryFixture.testOnlyConsumerHarness.productionConsumer).toBe(false);
    expect(deliveryScenarios.harness).toEqual({
      runner: 'frontend/tests/contract/plat009DeliveryHarness.test.js',
      command: 'npm test -- --run tests/contract/plat009DeliveryHarness.test.js',
      testOnly: true,
    });
    expect(deliveryScenarios.validations).toEqual(deliveryFixture.testOnlyConsumerHarness.validates);
    expect(deliveryScenarios.deduplicationIdentity).toEqual(['eventId', 'schemaVersion']);
    expect(deliveryScenarios.scenarios).toEqual(expect.arrayContaining([
      ...deliveryFixture.testOnlyConsumerHarness.scenarios,
      ...deliveryFixture.destinationValidation.mismatchCases,
    ]));
    expect(deliveryFixture.testOnlyConsumerHarness.excludedProductionConsumers).toEqual([
      'notification-service',
      'market-ai-service',
    ]);
  });

  it('validates DeliveryEnvelopeV1 and produces one effect for duplicate and replay delivery', () => {
    const harness = createHarness();
    const envelope = createEnvelope();

    const accepted = harness.deliver({ envelope });
    const duplicate = harness.deliver({ envelope });
    const replay = harness.deliver({ envelope, replay: true });

    expect(accepted).toMatchObject({
      eventId: envelope.eventId,
      schemaVersion: envelope.schemaVersion,
      correlationId: envelope.correlationId,
      deliveryStatus: 'accepted',
    });
    expect(Object.keys(accepted).sort()).toEqual([
      'acceptedAtUtc',
      'correlationId',
      'deliveryStatus',
      'eventId',
      'schemaVersion',
    ]);
    expect(duplicate.deliveryStatus).toBe('duplicate');
    expect(replay.deliveryStatus).toBe('duplicate');
    expect(harness.observableEffects).toHaveLength(1);
  });

  it.each([
    ['route consumer mismatch', { routeConsumer: 'portfolio-service' }],
    ['envelope destination mismatch', { envelope: createEnvelope({ destination: 'portfolio-service' }) }],
    [
      'route and envelope destination disagreement',
      { routeConsumer: 'portfolio-service', envelope: createEnvelope({ destination: 'trading-service' }) },
    ],
  ])('rejects %s as non-retryable with no observable effect', (_name, input) => {
    const harness = createHarness();
    expectNonRetryable(() => harness.deliver({ envelope: createEnvelope(), ...input }));
    expect(harness.observableEffects).toHaveLength(0);
  });

  it.each([
    ['event type', { eventType: 'unapproved.event' }],
    ['source', { source: 'unapproved-service' }],
    ['schema version', { schemaVersion: 2 }],
    ['contract version', { contractVersion: 2 }],
  ])('rejects an invalid %s before recording an effect', (_name, override) => {
    const harness = createHarness();
    expectNonRetryable(() => harness.deliver({ envelope: createEnvelope(override) }));
    expect(harness.observableEffects).toHaveLength(0);
  });
});
