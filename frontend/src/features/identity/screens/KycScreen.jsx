import { useState } from 'react';
import { AsyncState } from '../../../components/feedback/AsyncState';
import { FormError } from '../../../components/accessibility/FormError';
export function KycScreen({ state = 'loading', errors = {}, onSubmit = () => {} }) {
  const [draft, setDraft] = useState({});
  const update = (event) => setDraft({ ...draft, [event.target.name]: event.target.value });
  return <AsyncState state={state}><article aria-labelledby="kyc-title"><h2 id="kyc-title">KYC verification</h2><p>Eligibility and verification status.</p><form onSubmit={(event) => { event.preventDefault(); onSubmit(draft); }} noValidate><label htmlFor="full-name">Full name</label><input id="full-name" name="fullName" onChange={update} aria-describedby={errors.fullName ? 'full-name-error' : undefined} aria-invalid={Boolean(errors.fullName)} />{errors.fullName && <FormError id="full-name-error" message={errors.fullName} />}<button type="submit" disabled={state === 'validation' || state === 'denied'}>Submit for review</button></form></article></AsyncState>;
}
