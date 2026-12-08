import { AsyncState } from '../../../components/feedback/AsyncState';
import { FormError } from '../../../components/accessibility/FormError';
export function ProfileScreen({ state = 'loading', profile, error }) {
  return <AsyncState state={state}><article aria-labelledby="profile-title"><h2 id="profile-title">Profile</h2>{error && <FormError message={error} />}{profile ? <p>{profile.displayName || profile.name || 'Your profile'}</p> : <p>Your profile is ready to review.</p>}<button type="button">Edit profile</button></article></AsyncState>;
}
