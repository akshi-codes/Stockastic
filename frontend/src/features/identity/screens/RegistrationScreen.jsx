import { useEffect, useRef, useState } from 'react';
import { ArrowRight, Eye, EyeOff, LoaderCircle, RefreshCw } from 'lucide-react';
import { Link, useNavigate } from 'react-router-dom';
import { identityApi } from '../api';
import { useAuthPageTransition } from '../hooks/useAuthPageTransition';
import { getReadableErrorMessage, getReadableFieldErrors } from '../../../api/readableErrors';
import { Button } from '../../../components/ui/button';
import { Checkbox } from '../../../components/ui/checkbox';
import { Input } from '../../../components/ui/input';
import { Label } from '../../../components/ui/label';
import {
  FIELD_LIMITS,
  MOBILE_COUNTRY_CODE,
  passwordRequirements,
  registrationFieldMessages,
  toMobileDigits,
  toRegistrationMobile,
  validateRegistrationField,
} from '../validation';
import { FieldMessage, FormAlert, FormAlertAction, authInputClass, authSubmitClass, formAlertActionClass } from '../components/AuthFormFeedback';
import { AuthBrandLockup, authBrandPanelPadding } from '../components/AuthBrandLockup';

const fieldOrder = ['fullName', 'mobile', 'email', 'password', 'confirmPassword'];
const fieldIds = {
  fullName: 'registration-full-name',
  mobile: 'registration-mobile',
  email: 'registration-email',
  password: 'registration-password',
  confirmPassword: 'registration-confirm-password',
  consents: 'registration-terms',
};

const initialDraft = {
  email: '',
  mobile: '',
  password: '',
  confirmPassword: '',
  fullName: '',
  termsAccepted: false,
  privacyAccepted: false,
};

function validateDraft(draft) {
  const errors = {};
  fieldOrder.forEach((field) => {
    const message = validateRegistrationField(field, draft[field], draft);
    if (message) errors[field] = message;
  });

  if (!draft.termsAccepted || !draft.privacyAccepted) {
    errors.consents = registrationFieldMessages.consents;
  }

  return errors;
}

function toPayload(draft, policy) {
  return {
    email: draft.email.trim(),
    mobile: toRegistrationMobile(draft.mobile),
    password: draft.password,
    fullName: draft.fullName.trim(),
    consents: [
      draft.termsAccepted && { consentType: 'TERMS_OF_SERVICE', documentVersion: policy.termsOfServiceVersion },
      draft.privacyAccepted && { consentType: 'PRIVACY_NOTICE', documentVersion: policy.privacyNoticeVersion },
    ].filter(Boolean),
  };
}

const errorMessage = (error) => getReadableErrorMessage(error, { context: 'registration' });
const alreadyRegisteredMessage = getReadableErrorMessage({ code: 'DUPLICATE_REGISTRATION' });

export function RegistrationScreen({
  submit = identityApi.register,
  loadPolicy = identityApi.registrationPolicy,
  resolveStatus = identityApi.registrationStatus,
}) {
  const [draft, setDraft] = useState(initialDraft);
  const [state, setState] = useState('ready');
  const [policyState, setPolicyState] = useState('loading');
  const [policy, setPolicy] = useState(null);
  const [policyError, setPolicyError] = useState(null);
  const [errors, setErrors] = useState({});
  const [notice, setNotice] = useState(null);
  const [showPassword, setShowPassword] = useState(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState(false);
  const navigate = useNavigate();
  const errorSummaryRef = useRef(null);
  const policyReady = policyState === 'success' && Boolean(policy);
  const transitionToSignIn = useAuthPageTransition('/sign-in');

  const afterPaint = (callback) => {
    if (globalThis.requestAnimationFrame) globalThis.requestAnimationFrame(callback);
    else setTimeout(callback, 0);
  };
  const focusErrorSummary = () => afterPaint(() => errorSummaryRef.current?.focus());
  const focusField = (name) => afterPaint(() => document.getElementById(fieldIds[name])?.focus());

  const fetchPolicy = async () => {
    setPolicyState('loading');
    setPolicyError(null);
    try {
      const currentPolicy = await loadPolicy();
      if (!currentPolicy?.termsOfServiceVersion || !currentPolicy?.privacyNoticeVersion) {
        throw new Error('The current consent policy could not be confirmed.');
      }
      setPolicy(currentPolicy);
      setPolicyState('success');
    } catch {
      setPolicy(null);
      setPolicyError("We couldn't load the latest consent documents. You can keep filling in your details while we retry.");
      setPolicyState('unavailable');
    }
  };

  useEffect(() => {
    fetchPolicy();
  }, [loadPolicy]);

  const setField = (name, value) => {
    setDraft((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({
      ...current,
      [name]: undefined,
      ...(name === 'password' ? { confirmPassword: undefined } : {}),
      form: undefined,
    }));
    setNotice(null);
  };
  const update = (event) => setField(event.target.name, event.target.value);
  const updateMobile = (event) => setField('mobile', toMobileDigits(event.target.value));
  const pasteMobile = (event) => {
    event.preventDefault();
    setField('mobile', toMobileDigits(event.clipboardData.getData('text')));
  };

  const validateOnBlur = (event) => {
    const { name, value } = event.target;
    if (!value.trim()) return;
    setErrors((current) => ({
      ...current,
      [name]: validateRegistrationField(name, value, draft),
      ...(name === 'password' && draft.confirmPassword
        ? { confirmPassword: validateRegistrationField('confirmPassword', draft.confirmPassword, { password: value }) }
        : {}),
    }));
  };

  const updateConsent = (name, checked) => {
    setDraft((current) => ({ ...current, [name]: checked }));
    setErrors((current) => ({ ...current, consents: undefined, form: undefined }));
    setNotice(null);
  };

  const resolveBeforeRetry = async () => {
    setState('loading');
    setErrors({});
    setNotice(null);
    try {
      const result = await resolveStatus(draft.email.trim(), toRegistrationMobile(draft.mobile));
      if (result?.outcome === 'ALREADY_REGISTERED') {
        setErrors({ form: alreadyRegisteredMessage });
        setState('duplicate');
        focusErrorSummary();
      } else {
        setNotice('No account was created with these details. You can submit again.');
        setState('ready');
      }
    } catch (error) {
      setErrors({ form: errorMessage(error) });
      setState(error?.category === 'rateLimited' ? 'rateLimited' : 'uncertain');
      focusErrorSummary();
    }
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    if (!policyReady) return;

    const localErrors = validateDraft(draft);
    if (Object.keys(localErrors).length > 0) {
      setErrors(localErrors);
      setNotice(null);
      setState('validation');
      focusField([...fieldOrder, 'consents'].find((field) => localErrors[field]));
      return;
    }

    setState('loading');
    setErrors({});
    setNotice(null);
    try {
      await submit(toPayload(draft, policy));
      setDraft(initialDraft);
      setState('success');
      navigate('/market/discovery', { replace: true });
    } catch (error) {
      const fieldErrors = getReadableFieldErrors(error, registrationFieldMessages, { redactedField: 'password' });
      const nextState = error?.code === 'DUPLICATE_REGISTRATION'
        ? 'duplicate'
        : ['rateLimited', 'uncertain', 'unavailable'].includes(error?.category)
          ? error.category
          : 'validation';
      const hasFieldErrors = Object.keys(fieldErrors).length > 0;
      setErrors({ ...fieldErrors, form: nextState === 'validation' && hasFieldErrors ? undefined : errorMessage(error) });
      setState(nextState);
      if (nextState === 'validation' && hasFieldErrors) focusField([...fieldOrder, 'consents'].find((field) => fieldErrors[field]));
      else focusErrorSummary();
    }
  };

  const fieldError = (name) => errors[name];
  const describedBy = (name) => name === 'password' ? 'password-error password-guidance' : `${name}-error`;
  const needsStatusCheck = ['uncertain', 'unavailable'].includes(state) && Boolean(errors.form);
  const policyUnavailable = policyState === 'unavailable' && !errors.form;
  const feedbackMessage = errors.form || (policyUnavailable ? policyError : null) || notice;
  const feedbackTone = errors.form && !['rateLimited', 'uncertain', 'unavailable'].includes(state) ? 'error' : 'notice';
  const feedbackAction = state === 'duplicate'
    ? <Link to="/sign-in" onClick={transitionToSignIn} className={formAlertActionClass}>Sign in <ArrowRight aria-hidden="true" /></Link>
    : needsStatusCheck
      ? <FormAlertAction onClick={resolveBeforeRetry}>Check status <ArrowRight aria-hidden="true" /></FormAlertAction>
      : policyUnavailable
        ? <FormAlertAction onClick={fetchPolicy}><RefreshCw aria-hidden="true" /> Retry</FormAlertAction>
        : null;
  const loading = state === 'loading';

  return (
      <section className="min-h-screen bg-[var(--color-surface-base)] p-0 sm:p-4 lg:h-[100dvh] lg:min-h-0 lg:overflow-hidden lg:p-0" aria-labelledby="registration-title">
      <div className="mx-auto grid min-h-screen w-full min-w-0 overflow-hidden border border-[var(--color-border-subtle)] bg-[var(--color-surface-base)] sm:min-h-[calc(100vh-2rem)] lg:h-full lg:min-h-0 lg:grid-cols-[57.64%_42.36%]">
        <div className="auth-form-panel order-2 min-w-0 px-5 py-10 sm:px-12 lg:order-1 lg:overflow-y-auto lg:pb-12 lg:pl-[7.64vw] lg:pr-[6.39vw] lg:pt-[6.5rem]">
          <div className="auth-form-copy-register mx-auto w-full max-w-[39.25rem] min-w-0">
            <header>
              <p className="text-[0.8125rem] font-bold uppercase leading-none text-[var(--color-brand-red-orange)]">Create account</p>
              <h1 id="registration-title" className="!mt-7 text-[2rem] font-bold leading-tight tracking-[-0.02em] text-[var(--color-text-primary)] sm:text-[2.375rem]">Make room for better decisions</h1>
              <p className="!mt-4 text-lg text-[var(--color-text-muted)]">Register once, then complete your profile and KYC securely.</p>
            </header>

            <form onSubmit={handleSubmit} noValidate aria-busy={state === 'loading'} aria-describedby="registration-form-error" className="!mt-8 space-y-1">
              <div className="grid min-w-0 gap-x-6 sm:grid-cols-2">
                <div className="min-w-0">
                  <Label htmlFor="registration-full-name">Full name</Label>
                  <Input id="registration-full-name" name="fullName" autoComplete="name" placeholder="Alex Morgan" maxLength={FIELD_LIMITS.fullName} value={draft.fullName} onChange={update} onBlur={validateOnBlur} required aria-invalid={Boolean(fieldError('fullName'))} aria-describedby={describedBy('fullName')} className={authInputClass} />
                  <FieldMessage id="fullName-error" message={fieldError('fullName')} />
                </div>
                <div className="min-w-0">
                  <Label htmlFor="registration-mobile">Mobile number</Label>
                  <div className="relative mt-2">
                    <span aria-hidden="true" className="pointer-events-none absolute inset-y-0 left-0 flex items-center gap-3 pl-6 text-base font-medium text-[var(--color-text-primary)]">
                      {MOBILE_COUNTRY_CODE}<span className="h-6 w-px bg-[var(--color-border-subtle)]" />
                    </span>
                    <Input id="registration-mobile" name="mobile" type="tel" inputMode="numeric" pattern="[6-9][0-9]{9}" autoComplete="tel-national" placeholder="98765 43210" maxLength={FIELD_LIMITS.mobile} value={draft.mobile} onChange={updateMobile} onPaste={pasteMobile} onBlur={validateOnBlur} required aria-invalid={Boolean(fieldError('mobile'))} aria-describedby={describedBy('mobile')} className={`${authInputClass} mt-0 pl-[4.75rem] tabular-nums tracking-wide`} />
                  </div>
                  <FieldMessage id="mobile-error" message={fieldError('mobile')} />
                </div>
              </div>

              <div>
                <Label htmlFor="registration-email">Email address</Label>
                <Input id="registration-email" name="email" type="email" autoComplete="email" autoCapitalize="none" spellCheck={false} placeholder="you@example.com" maxLength={FIELD_LIMITS.email} value={draft.email} onChange={update} onBlur={validateOnBlur} required aria-invalid={Boolean(fieldError('email'))} aria-describedby={describedBy('email')} className={authInputClass} />
                <FieldMessage id="email-error" message={fieldError('email')} />
              </div>

              <div className="grid min-w-0 gap-x-6 sm:grid-cols-2">
                <div className="min-w-0">
                  <Label htmlFor="registration-password">Password</Label>
                  <div className="relative mt-2">
                    <Input id="registration-password" name="password" type={showPassword ? 'text' : 'password'} autoComplete="new-password" placeholder="Create a password" maxLength={FIELD_LIMITS.password} value={draft.password} onChange={update} onBlur={validateOnBlur} required aria-invalid={Boolean(fieldError('password'))} aria-describedby={describedBy('password')} className={`${authInputClass} mt-0 pr-14`} />
                    <Button type="button" variant="ghost" size="icon" className="absolute right-2 top-2 rounded-full text-[var(--color-text-muted)] hover:text-[var(--color-text-primary)]" onClick={() => setShowPassword((value) => !value)} aria-label={showPassword ? 'Hide password' : 'Show password'} aria-pressed={showPassword}>{showPassword ? <EyeOff aria-hidden="true" /> : <Eye aria-hidden="true" />}</Button>
                  </div>
                  <FieldMessage id="password-error" message={fieldError('password')} helper={passwordRequirements} />
                  <span id="password-guidance" className="sr-only">Use at least 12 characters, including a capital letter, a number, and a symbol.</span>
                </div>
                <div className="min-w-0">
                  <Label htmlFor="registration-confirm-password">Confirm password</Label>
                  <div className="relative mt-2">
                    <Input id="registration-confirm-password" name="confirmPassword" type={showConfirmPassword ? 'text' : 'password'} autoComplete="new-password" placeholder="Re-enter your password" maxLength={FIELD_LIMITS.password} value={draft.confirmPassword} onChange={update} onBlur={validateOnBlur} required aria-invalid={Boolean(fieldError('confirmPassword'))} aria-describedby={describedBy('confirmPassword')} className={`${authInputClass} mt-0 pr-14`} />
                    <Button type="button" variant="ghost" size="icon" className="absolute right-2 top-2 rounded-full text-[var(--color-text-muted)] hover:text-[var(--color-text-primary)]" onClick={() => setShowConfirmPassword((value) => !value)} aria-label={showConfirmPassword ? 'Hide confirmation password' : 'Show confirmation password'} aria-pressed={showConfirmPassword}>{showConfirmPassword ? <EyeOff aria-hidden="true" /> : <Eye aria-hidden="true" />}</Button>
                  </div>
                  <FieldMessage id="confirmPassword-error" message={fieldError('confirmPassword')} />
                </div>
              </div>

              <fieldset className="grid gap-3 pt-[0.625rem] sm:grid-cols-2" disabled={!policyReady} aria-describedby="consents-error">
                <legend className="sr-only">Required consent</legend>
                <div className="flex min-w-0 items-start gap-3">
                  <Checkbox id="registration-terms" checked={draft.termsAccepted} onCheckedChange={(checked) => updateConsent('termsAccepted', checked)} aria-invalid={Boolean(fieldError('consents'))} />
                  <Label htmlFor="registration-terms" className="cursor-pointer text-sm font-normal leading-4 text-[var(--color-text-muted)]">I accept the Terms of Service.</Label>
                </div>
                <div className="flex min-w-0 items-start gap-3">
                  <Checkbox id="registration-privacy" checked={draft.privacyAccepted} onCheckedChange={(checked) => updateConsent('privacyAccepted', checked)} aria-invalid={Boolean(fieldError('consents'))} />
                  <Label htmlFor="registration-privacy" className="cursor-pointer text-sm font-normal leading-4 text-[var(--color-text-muted)]">I accept the Privacy Notice.</Label>
                </div>
              </fieldset>
              <FieldMessage id="consents-error" message={fieldError('consents')} />

              <FormAlert
                ref={errorSummaryRef}
                id="registration-form-error"
                message={feedbackMessage}
                tone={feedbackTone}
                action={feedbackAction}
                announcement={state === 'validation' ? 'Correct the highlighted fields before creating your account.' : policyReady ? 'Consent documents are ready.' : 'Loading the latest consent documents.'}
              />

              <Button type="submit" size="lg" className={authSubmitClass} disabled={state === 'loading' || !policyReady}>
                {loading ? <><LoaderCircle aria-hidden="true" className="animate-spin" /> Creating account…</> : policyReady ? 'Create account' : 'Waiting for consent documents'}
              </Button>
            </form>

            <p className="!mt-10 text-sm text-[var(--color-text-muted)]">Already have an account? <Link to="/sign-in" onClick={transitionToSignIn} className="rounded-sm font-bold text-[var(--color-brand-red-orange)] hover:underline focus-visible:ring-2 focus-visible:ring-[var(--color-focus-ring)]">Sign in</Link></p>
          </div>
        </div>

        <aside className={`auth-brand-panel relative order-1 min-h-[25rem] min-w-0 overflow-hidden bg-[var(--color-brand-solid-blue)] text-[var(--color-brand-white)] lg:order-2 lg:h-full lg:min-h-0 lg:overflow-visible ${authBrandPanelPadding}`} aria-label="Stockastic registration introduction">
          <div aria-hidden="true" className="auth-circle-large absolute -right-3 top-0 size-[15rem] rounded-full bg-[var(--color-brand-red-orange)] sm:size-[18rem] lg:size-[21.125rem]" />
          <div aria-hidden="true" className="auth-circle-small absolute -left-12 bottom-[10.3rem] size-[11.75rem] rounded-full bg-[var(--color-brand-red-orange)] opacity-55" />

          <div className="relative z-10 flex h-full min-h-[21.5rem] flex-col lg:min-h-[51.75rem]">
            <AuthBrandLockup />
            <div className="auth-brand-copy-register mt-16 max-w-[27rem] lg:ml-[calc(4.75rem_-_3.26vw)] lg:mt-[10.75rem]">
              <p className="text-[0.8125rem] font-bold uppercase leading-none text-[var(--color-brand-red-orange)]">Start with clarity</p>
              <h2 className="!mt-6 text-[2.375rem] font-bold leading-[1.08] tracking-[-0.02em] sm:text-[2.875rem]">A better way to<br />follow your future.</h2>
              <p className="!mt-10 max-w-[23rem] text-lg leading-[1.55] text-[var(--color-solid-blue-30)]">Create your investor account and build<br className="hidden xl:block" /> a calmer, more informed routine.</p>
            </div>
          </div>
        </aside>
      </div>
      </section>
  );
}
