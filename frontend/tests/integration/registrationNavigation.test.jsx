import { beforeEach, describe, expect, it, vi } from 'vitest';
import { RegistrationScreen } from '../../src/features/identity/screens/RegistrationScreen';

const { navigate, useState, setDraft } = vi.hoisted(() => ({
  navigate: vi.fn(), useState: vi.fn(), setDraft: vi.fn(),
}));
vi.mock('react', async (importActual) => ({
  ...await importActual(), useState, useEffect: vi.fn(), useRef: () => ({ current: null }),
}));
vi.mock('react-router-dom', async (importActual) => ({
  ...await importActual(), useNavigate: () => navigate,
}));
vi.mock('../../src/features/identity/hooks/useAuthPageTransition', () => ({
  useAuthPageTransition: () => vi.fn(),
}));

function findForm(element) {
  if (!element || typeof element !== 'object') return null;
  if (element.type === 'form') return element;
  return [element.props?.children].flat(Infinity).map(findForm).find(Boolean);
}

describe('registration submit navigation', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    const states = [
      { email: 'investor@example.test', mobile: '9876543210', password: 'ValidPassword!123',
        confirmPassword: 'ValidPassword!123', fullName: 'Test Investor', termsAccepted: true, privacyAccepted: true },
      'ready', 'success', { termsOfServiceVersion: '2026-08', privacyNoticeVersion: '2026-08' },
      null, {}, false,
    ];
    let index = 0;
    useState.mockImplementation(() => [states[index], index++ === 0 ? setDraft : vi.fn()]);
  });

  it('waits for registration success, clears the password and replaces browser history', async () => {
    let complete;
    const submit = vi.fn(() => new Promise((resolve) => { complete = resolve; }));
    const form = findForm(RegistrationScreen({ submit }));
    const pending = form.props.onSubmit({ preventDefault: vi.fn() });
    expect(navigate).not.toHaveBeenCalled();
    expect(submit).toHaveBeenCalledTimes(1);
    expect(submit).toHaveBeenCalledWith(expect.objectContaining({ mobile: '+919876543210', password: 'ValidPassword!123' }));
    expect(submit.mock.calls[0][0]).not.toHaveProperty('confirmPassword');
    complete({ userId: 'registered-user', role: 'INVESTOR' });
    await pending;
    expect(setDraft).toHaveBeenCalledWith(expect.objectContaining({ password: '', email: '' }));
    expect(navigate).toHaveBeenCalledTimes(1);
    expect(navigate).toHaveBeenCalledWith('/market/discovery', { replace: true });
  });

  it('keeps the user on the form after a rejected registration', async () => {
    const form = findForm(RegistrationScreen({ submit: vi.fn().mockRejectedValue({
      code: 'DUPLICATE_REGISTRATION', message: 'Already registered',
    }) }));
    await form.props.onSubmit({ preventDefault: vi.fn() });
    expect(navigate).not.toHaveBeenCalled();
    expect(setDraft).not.toHaveBeenCalled();
  });
});
