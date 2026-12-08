import { useRef, useState } from 'react';
import { Eye, EyeOff, LoaderCircle } from 'lucide-react';
import { useDispatch } from 'react-redux';
import { Link, useLocation, useNavigate } from 'react-router-dom';
import { identityApi } from '../api';
import { useAuthPageTransition } from '../hooks/useAuthPageTransition';
import { setAccessToken } from '../../../api/gatewayClient';
import { getReadableErrorMessage } from '../../../api/readableErrors';
import { hydrateCurrentUser } from '../../../store/sessionEffects';
import { authenticatedDestination } from '../../../routes/redirectPolicy';
import { Button } from '../../../components/ui/button';
import { Input } from '../../../components/ui/input';
import { Label } from '../../../components/ui/label';
import { FIELD_LIMITS, toLoginIdentifier, validateLoginField } from '../validation';
import { FieldMessage, FormAlert, authInputClass, authSubmitClass } from '../components/AuthFormFeedback';
import { AuthBrandLockup, authBrandPanelPadding } from '../components/AuthBrandLockup';

const emptyDraft = { identifier: '', password: '' };
const fieldIds = { identifier: 'login-identifier', password: 'login-password' };
const localErrors = (draft) => Object.fromEntries(Object.keys(fieldIds)
  .map((field) => [field, validateLoginField(field, draft[field])]).filter(([, message]) => message));

export function LoginScreen() {
  const [draft, setDraft] = useState(emptyDraft);
  const [errors, setErrors] = useState({});
  const [state, setState] = useState('empty');
  const [showPassword, setShowPassword] = useState(false);
  const errorSummaryRef = useRef(null);
  const dispatch = useDispatch();
  const navigate = useNavigate();
  const location = useLocation();
  const transitionToRegistration = useAuthPageTransition('/identity/register');
  const update = (event) => {
    const { name, value } = event.target;
    setDraft((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined, form: undefined }));
  };
  const validateOnBlur = (event) => {
    const { name, value } = event.target;
    if (value.trim()) setErrors((current) => ({ ...current, [name]: validateLoginField(name, value) }));
  };

  const submit = async (event) => {
    event.preventDefault();
    const nextErrors = localErrors(draft);
    if (Object.keys(nextErrors).length) {
      setErrors(nextErrors); setState('validation');
      queueMicrotask(() => document.getElementById(fieldIds[Object.keys(nextErrors)[0]])?.focus());
      return;
    }
    setErrors({}); setState('loading');
    try {
      const result = await identityApi.login({ identifier: toLoginIdentifier(draft.identifier), password: draft.password });
      setAccessToken(result.accessToken);
      const user = await hydrateCurrentUser(dispatch, identityApi.session);
      setDraft((current) => ({ ...current, password: '' }));
      setState('success');
      navigate(authenticatedDestination(user, location.search), { replace: true });
    } catch (error) {
      setDraft((current) => ({ ...current, password: '' }));
      setState(error.category || 'failure');
      setErrors({ form: getReadableErrorMessage(error, { context: 'signIn' }) });
      queueMicrotask(() => errorSummaryRef.current?.focus());
    }
  };

  const loading = state === 'loading';

  return (
      <section className="min-h-screen bg-[var(--color-surface-base)] p-0 sm:p-4 lg:h-[100dvh] lg:min-h-0 lg:overflow-hidden lg:p-0" aria-labelledby="sign-in-title">
      <div className="mx-auto grid min-h-screen w-full min-w-0 overflow-hidden border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] sm:min-h-[calc(100vh-2rem)] lg:h-full lg:min-h-0 lg:grid-cols-[42.36%_57.64%]">
        <aside className={`auth-brand-panel relative min-h-[25rem] min-w-0 overflow-hidden bg-[var(--color-brand-solid-blue)] text-[var(--color-brand-white)] lg:h-full lg:min-h-0 lg:overflow-visible ${authBrandPanelPadding}`} aria-label="Stockastic sign-in introduction">
          <div aria-hidden="true" className="auth-circle-small absolute -right-8 top-[4.8rem] size-[11.75rem] rounded-full bg-[var(--color-brand-red-orange)] opacity-55 lg:-right-8 lg:top-[4.4rem]" />
          <div aria-hidden="true" className="auth-circle-large absolute bottom-[4.6rem] left-[25.4%] size-[15rem] rounded-full bg-[var(--color-brand-red-orange)] sm:size-[18rem] lg:bottom-[4.6rem] lg:left-[35.8%] lg:size-[21.125rem]" />
          <img src="/assets/illustrations/dots-pattern-over-dark-bg.svg" alt="" className="pointer-events-none absolute bottom-[9rem] left-7 h-[4.5rem] w-[8rem] object-cover object-top sm:left-10 lg:bottom-[12.6rem] lg:left-[13.2%]" />

          <div className="relative z-10 flex h-full min-h-[21.5rem] flex-col lg:min-h-[51.75rem]">
            <AuthBrandLockup />
            <div className="auth-brand-copy-signin mt-16 max-w-[25rem] lg:ml-[2.02vw] lg:mt-[10.75rem]">
              <p className="text-[0.8125rem] font-bold uppercase leading-none text-[var(--color-brand-red-orange)]">Welcome back</p>
              <h2 className="!mt-7 text-[2.375rem] font-bold leading-[1.08] tracking-[-0.02em] sm:text-[2.875rem]">Your next move<br />starts here.</h2>
              <p className="!mt-9 max-w-[22rem] text-lg leading-[1.55] text-[var(--color-solid-blue-20)]">Pick up where you left off — research,<br className="hidden xl:block" /> review, and invest with more clarity.</p>
            </div>
          </div>
        </aside>

        <div className="auth-form-panel flex min-w-0 items-start px-5 py-10 sm:px-12 lg:overflow-y-auto lg:py-0 lg:pb-10 lg:pl-[14.58vw] lg:pr-[8.33vw] lg:pt-[9.75rem]">
          <div className="auth-form-copy-signin mx-auto w-full max-w-[31.25rem] min-w-0 lg:mx-0">
            <header>
              <p className="text-[0.8125rem] font-bold uppercase leading-none text-[var(--color-brand-red-orange)]">Sign in</p>
              <h1 id="sign-in-title" className="!mt-7 text-[2rem] font-bold leading-tight tracking-[-0.02em] text-[var(--color-text-primary)] sm:text-[2.375rem]">Welcome back</h1>
              <p className="!mt-4 text-lg text-[var(--color-text-muted)]">Log in to view your market and portfolio workspace.</p>
            </header>

            <form className="!mt-8 space-y-1" onSubmit={submit} noValidate aria-busy={state === 'loading'} aria-describedby="login-form-error">
              <div>
                <Label htmlFor="login-identifier">Email address or mobile number</Label>
                <Input id="login-identifier" name="identifier" autoComplete="username" autoCapitalize="none" spellCheck={false} placeholder="you@example.com" maxLength={FIELD_LIMITS.identifier} value={draft.identifier} onChange={update} onBlur={validateOnBlur} required aria-invalid={Boolean(errors.identifier)} aria-describedby="login-identifier-error" className={authInputClass} />
                <FieldMessage id="login-identifier-error" message={errors.identifier} />
              </div>

              <div>
                <Label htmlFor="login-password">Password</Label>
                <div className="relative mt-2">
                  <Input id="login-password" name="password" type={showPassword ? 'text' : 'password'} autoComplete="current-password" placeholder="Enter your password" maxLength={FIELD_LIMITS.password} value={draft.password} onChange={update} required aria-invalid={Boolean(errors.password)} aria-describedby="login-password-error" className={`${authInputClass} mt-0 pr-14`} />
                  <Button type="button" variant="ghost" size="icon" className="absolute right-2 top-2 rounded-full text-[var(--color-text-muted)] hover:text-[var(--color-text-primary)]" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'} aria-pressed={showPassword}>{showPassword ? <EyeOff aria-hidden="true" /> : <Eye aria-hidden="true" />}</Button>
                </div>
                <FieldMessage id="login-password-error" message={errors.password} />
              </div>

              <FormAlert
                ref={errorSummaryRef}
                id="login-form-error"
                message={errors.form}
                tone={['rateLimited', 'unavailable', 'uncertain'].includes(state) ? 'notice' : 'error'}
                announcement={state === 'validation' ? 'Correct the highlighted fields before signing in.' : state === 'success' ? 'Sign-in successful.' : ''}
              />

              <Button type="submit" size="lg" className={authSubmitClass} disabled={loading}>
                {loading ? <><LoaderCircle aria-hidden="true" className="animate-spin" /> Signing in…</> : 'Sign in'}
              </Button>
            </form>

            <p className="!mt-9 text-sm text-[var(--color-text-muted)]">New to Stockastic? <Link to="/identity/register" onClick={transitionToRegistration} className="rounded-sm font-bold text-[var(--color-brand-red-orange)] hover:underline focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)]">Create an account</Link></p>
            <p className="!mt-14 text-sm text-[var(--color-text-muted)]">Your account is protected by Stockastic’s secure authentication controls.</p>
          </div>
        </div>
      </div>
      </section>
  );
}
