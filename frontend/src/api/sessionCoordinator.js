const LOCK_NAME = 'stockastic:session-refresh';
const CHANNEL_NAME = 'stockastic:session';
const DEFAULT_TIMEOUT_MS = 8000;
const MESSAGE_TYPES = new Set(['refresh-started', 'refresh-succeeded', 'refresh-failed', 'session-invalidated']);

export class SessionCoordinationError extends Error {
  constructor(reason) {
    super(`Session coordination failed: ${reason}`);
    this.name = 'SessionCoordinationError';
    this.reason = reason;
  }
}

const nonce = () => globalThis.crypto?.randomUUID?.() || `session-${Date.now()}-${Math.random().toString(16).slice(2)}`;

export function createSessionCoordinator({
  locks = globalThis.navigator?.locks,
  BroadcastChannelImpl = globalThis.BroadcastChannel,
  timeoutMs = DEFAULT_TIMEOUT_MS,
  now = () => Date.now(),
} = {}) {
  let generation = 0;
  let inFlight = null;
  let channel = null;
  let lastSuccess = null;
  const listeners = new Set();

  const validMessage = (message) => message
    && MESSAGE_TYPES.has(message.type)
    && typeof message.requestId === 'string'
    && Number.isSafeInteger(message.generation)
    && typeof message.occurredAt === 'number'
    && (message.type !== 'refresh-succeeded' || typeof message.accessToken === 'string');

  const notify = (message) => listeners.forEach((listener) => listener(message));

  const receive = (event) => {
    const message = event?.data;
    if (!validMessage(message) || message.generation < generation || now() - message.occurredAt > timeoutMs) return;
    generation = message.generation;
    if (message.type === 'refresh-succeeded') lastSuccess = message;
    if (message.type === 'refresh-failed' || message.type === 'session-invalidated') lastSuccess = null;
    notify(message);
  };

  const ensureChannel = () => {
    if (!locks?.request || typeof BroadcastChannelImpl !== 'function') {
      throw new SessionCoordinationError('unsupported');
    }
    if (!channel) {
      channel = new BroadcastChannelImpl(CHANNEL_NAME);
      channel.addEventListener?.('message', receive);
      if (!channel.addEventListener) channel.onmessage = receive;
    }
    return channel;
  };

  const publish = (message) => ensureChannel().postMessage(message);

  const waitForPeer = (capturedGeneration) => {
    let listener;
    let timer;
    const promise = new Promise((resolve, reject) => {
      timer = globalThis.setTimeout(() => {
      listeners.delete(listener);
      reject(new SessionCoordinationError('timeout'));
      }, timeoutMs);
      listener = (message) => {
        if (message.generation <= capturedGeneration) return;
        globalThis.clearTimeout(timer);
        listeners.delete(listener);
        if (message.type === 'refresh-succeeded') {
          resolve({ accessToken: message.accessToken, generation: message.generation, leader: false });
        } else if (message.type === 'refresh-failed' || message.type === 'session-invalidated') {
          reject(new SessionCoordinationError(message.type));
        }
      };
      listeners.add(listener);
    });
    return { promise, cancel: () => { globalThis.clearTimeout(timer); listeners.delete(listener); } };
  };

  const coordinate = (execute) => {
    if (inFlight) return inFlight;
    try {
      ensureChannel();
    } catch (error) {
      return Promise.reject(error);
    }
    const capturedGeneration = generation;
    const requestId = nonce();
    const peer = waitForPeer(capturedGeneration);
    const leadership = locks.request(LOCK_NAME, async () => {
      if (generation > capturedGeneration) {
        if (lastSuccess?.accessToken) return { accessToken: lastSuccess.accessToken, generation, leader: false };
        throw new SessionCoordinationError('superseded');
      }
      publish({ type: 'refresh-started', requestId, generation: capturedGeneration, occurredAt: now() });
      try {
        const result = await execute();
        if (generation !== capturedGeneration) throw new SessionCoordinationError('superseded');
        const accessToken = result?.accessToken;
        if (typeof accessToken !== 'string' || !accessToken) throw new SessionCoordinationError('malformed-response');
        generation += 1;
        lastSuccess = { type: 'refresh-succeeded', requestId, generation, accessToken, occurredAt: now() };
        publish(lastSuccess);
        return { ...result, generation, leader: true };
      } catch (error) {
        if (generation === capturedGeneration) generation += 1;
        lastSuccess = null;
        publish({ type: 'refresh-failed', requestId, generation, occurredAt: now() });
        throw error instanceof SessionCoordinationError ? error : new SessionCoordinationError('ambiguous-response');
      }
    });
    inFlight = Promise.race([leadership, peer.promise]).catch((error) => {
      if (error instanceof SessionCoordinationError && error.reason === 'timeout') invalidate();
      throw error;
    }).finally(() => {
      peer.cancel();
      inFlight = null;
    });
    return inFlight;
  };

  const invalidate = () => {
    generation += 1;
    lastSuccess = null;
    const message = { type: 'session-invalidated', requestId: nonce(), generation, occurredAt: now() };
    try { publish(message); } catch { /* unsupported clients are already local-only and signed out */ }
    notify(message);
    return generation;
  };

  const subscribe = (listener) => {
    ensureChannel();
    listeners.add(listener);
    return () => listeners.delete(listener);
  };

  const dispose = () => {
    channel?.removeEventListener?.('message', receive);
    channel?.close?.();
    channel = null;
    listeners.clear();
    inFlight = null;
  };

  return { coordinate, invalidate, subscribe, dispose, generation: () => generation };
}

export const sessionCoordinator = createSessionCoordinator();
