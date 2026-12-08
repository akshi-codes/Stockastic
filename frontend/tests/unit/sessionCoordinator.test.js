import { describe, expect, it } from 'vitest';
import { createSessionCoordinator } from '../../src/api/sessionCoordinator';

class Channel {
  static channels = new Map();
  constructor(name) { this.name = name; this.listeners = new Set(); Channel.channels.set(name, [...(Channel.channels.get(name) || []), this]); }
  addEventListener(_type, listener) { this.listeners.add(listener); }
  removeEventListener(_type, listener) { this.listeners.delete(listener); }
  postMessage(data) { (Channel.channels.get(this.name) || []).filter((item) => item !== this).forEach((item) => item.listeners.forEach((listener) => listener({ data }))); }
  close() { Channel.channels.set(this.name, (Channel.channels.get(this.name) || []).filter((item) => item !== this)); }
}

const locks = (() => {
  let tail = Promise.resolve();
  return { request: (_name, callback) => { const next = tail.then(callback); tail = next.catch(() => {}); return next; } };
})();

describe('session coordinator', () => {
  it('uses one same-tab refresh and keeps the token ephemeral', async () => {
    const coordinator = createSessionCoordinator({ locks, BroadcastChannelImpl: Channel });
    let calls = 0;
    const execute = async () => { calls += 1; return { accessToken: 'memory-token' }; };
    const [first, second] = await Promise.all([coordinator.coordinate(execute), coordinator.coordinate(execute)]);
    expect(calls).toBe(1);
    expect(first.accessToken).toBe('memory-token');
    expect(second.accessToken).toBe('memory-token');
    coordinator.dispose();
  });

  it('elects one leader across tabs and a waiter consumes the transient result', async () => {
    const first = createSessionCoordinator({ locks, BroadcastChannelImpl: Channel });
    const second = createSessionCoordinator({ locks, BroadcastChannelImpl: Channel });
    let calls = 0;
    const execute = async () => { calls += 1; return { accessToken: 'rotated-token' }; };
    const [leader, waiter] = await Promise.all([first.coordinate(execute), second.coordinate(execute)]);
    expect(calls).toBe(1);
    expect([leader.leader, waiter.leader]).toContain(false);
    first.dispose(); second.dispose();
  });

  it('fails closed when coordination is unavailable or invalidation wins', async () => {
    const unsupported = createSessionCoordinator({ locks: null, BroadcastChannelImpl: null });
    await expect(unsupported.coordinate(async () => ({ accessToken: 'x' }))).rejects.toMatchObject({ reason: 'unsupported' });

    const coordinator = createSessionCoordinator({ locks, BroadcastChannelImpl: Channel });
    let release;
    const pending = coordinator.coordinate(() => new Promise((resolve) => { release = resolve; }));
    await Promise.resolve();
    coordinator.invalidate();
    release({ accessToken: 'late-token' });
    await expect(pending).rejects.toMatchObject({ reason: 'session-invalidated' });
    coordinator.dispose();
  });

  it('fails closed when coordination times out and ignores the late result', async () => {
    const directLocks = { request: (_name, callback) => callback() };
    const coordinator = createSessionCoordinator({
      locks: directLocks,
      BroadcastChannelImpl: Channel,
      timeoutMs: 5,
    });

    const pending = coordinator.coordinate(() => new Promise((resolve) => {
      globalThis.setTimeout(() => resolve({ accessToken: 'late-token' }), 20);
    }));

    await expect(pending).rejects.toMatchObject({ reason: 'timeout' });
    await new Promise((resolve) => { globalThis.setTimeout(resolve, 25); });
    coordinator.dispose();
  });
});
