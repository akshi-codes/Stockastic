import { redact } from '../../src/api/errorHandling';
export const safeFixture = redact({ token: 'secret', message: 'safe', nested: { bankAccount: 'private' } });
export const assertRedacted = (value) => !/secret|private|token/i.test(JSON.stringify(redact(value)));
