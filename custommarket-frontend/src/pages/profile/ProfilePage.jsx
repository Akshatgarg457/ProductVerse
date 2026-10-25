import { useEffect, useMemo, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import Button from '../../components/common/Button';
import { useAuth } from '../../context/AuthContext';
import { changePassword, fetchProfile, updateProfile } from '../../services/profile';
import { getApiErrorMessage, getApiFieldErrors } from '../../utils/apiError';
import { formatDateTime } from '../../utils/format';
import './ProfilePage.css';

const NAME_MAX = 100;
const USERNAME_MIN = 3;
const USERNAME_MAX = 50;
const IMAGE_MAX = 2048;
const PASSWORD_MIN = 8;
const PASSWORD_MAX = 72;

const PROFILE_FIELDS = ['name', 'username', 'profileImage'];
const PASSWORD_FIELDS = ['currentPassword', 'newPassword'];

const QUICK_LINKS = [
  {
    to: '/orders',
    label: 'My Orders',
    description: 'Track your orders and payments.',
  },
  {
    to: '/cart',
    label: 'Cart',
    description: 'Review your cart and check out.',
  },
  {
    to: '/designs',
    label: 'My Designs',
    description: 'Open the designs you have saved.',
  },
  {
    to: '/community',
    label: 'Community',
    description: 'See community designs and activity.',
  },
  {
    to: '/marketplace',
    label: 'Marketplace',
    description: 'Browse products to customize and buy.',
  },
];

function getInitials(name, username) {
  const source = (name || username || '?').trim();
  return source
    .split(' ')
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0])
    .join('')
    .toUpperCase() || '?';
}

function Avatar({ profile }) {
  const [broken, setBroken] = useState(false);
  const url = profile?.profileImage;

  if (url && !broken) {
    return (
      <img
        className="cm-profile__avatar-img"
        src={url}
        alt=""
        onError={() => setBroken(true)}
      />
    );
  }

  return (
    <span className="cm-profile__avatar" aria-hidden="true">
      {getInitials(profile?.name, profile?.username)}
    </span>
  );
}

function ProfileSkeleton() {
  return (
    <div className="cm-profile__skeleton" role="status" aria-live="polite">
      <span className="cm-sr-only">Loading your profile…</span>
      <div className="cm-profile__skeleton-identity" aria-hidden="true">
        <span className="cm-skeleton cm-profile__skeleton-avatar" />
        <div className="cm-profile__skeleton-identity-lines">
          <span className="cm-skeleton cm-profile__skeleton-line cm-profile__skeleton-line--name" />
          <span className="cm-skeleton cm-profile__skeleton-line cm-profile__skeleton-line--short" />
        </div>
      </div>
      <div className="cm-profile__skeleton-grid" aria-hidden="true">
        <span className="cm-skeleton cm-profile__skeleton-panel" />
        <span className="cm-skeleton cm-profile__skeleton-panel cm-profile__skeleton-panel--aside" />
      </div>
    </div>
  );
}

function ProfileState({ tone = 'default', title, message, children }) {
  const isError = tone === 'error';

  return (
    <div className="cm-profile__state" role={isError ? 'alert' : undefined}>
      <span
        className={`cm-profile__state-icon ${isError ? 'is-error' : ''}`.trim()}
        aria-hidden="true"
      >
        <svg viewBox="0 0 24 24" width="34" height="34" fill="none" stroke="currentColor" strokeWidth="1.5">
          {isError ? (
            <>
              <path d="M12 4 2.8 20h18.4L12 4Z" strokeLinejoin="round" />
              <path d="M12 9.5v4.5" strokeLinecap="round" />
              <circle cx="12" cy="17" r="0.9" fill="currentColor" stroke="none" />
            </>
          ) : (
            <>
              <circle cx="12" cy="12" r="8.5" />
              <circle cx="12" cy="10" r="3" />
              <path d="M5.8 18.2c1.3-2.3 3.6-3.7 6.2-3.7s4.9 1.4 6.2 3.7" strokeLinecap="round" />
            </>
          )}
        </svg>
      </span>
      <h2>{title}</h2>
      <p>{message}</p>
      {children}
    </div>
  );
}

function ProfileField({ id, label, error, hint, counter, counterLimit, children }) {
  return (
    <div className="cm-profile__field">
      <label htmlFor={id}>{label}</label>
      {children}
      <div className="cm-profile__field-meta">
        {error ? (
          <p className="cm-profile__field-error" id={`${id}-error`} role="alert">
            {error}
          </p>
        ) : hint ? (
          <span id={`${id}-hint`}>{hint}</span>
        ) : (
          <span />
        )}
        {counterLimit !== undefined && (
          <span className={`cm-profile__counter ${counter >= counterLimit ? 'is-limit' : ''}`.trim()}>
            {counter}/{counterLimit}
          </span>
        )}
      </div>
    </div>
  );
}

function ProfilePage() {
  const { logout, refreshUser } = useAuth();

  const [reloadKey, setReloadKey] = useState(0);
  const [state, setState] = useState({ key: null, profile: null, error: '' });
  const [notice, setNotice] = useState(null);

  const [draft, setDraft] = useState(null);
  const [profileFieldErrors, setProfileFieldErrors] = useState({});
  const [profileFormError, setProfileFormError] = useState('');
  const [savingProfile, setSavingProfile] = useState(false);
  const savingProfileRef = useRef(false);

  const [pwDraft, setPwDraft] = useState({ currentPassword: '', newPassword: '' });
  const [pwFieldErrors, setPwFieldErrors] = useState({});
  const [pwFormError, setPwFormError] = useState('');
  const [savingPassword, setSavingPassword] = useState(false);
  const savingPasswordRef = useRef(false);

  const requestKey = reloadKey;
  const isLoading = state.key !== requestKey;
  const profile = state.profile;

  const isDirty = useMemo(() => {
    if (!profile || !draft) return false;
    const same = (draftValue, original) =>
      draftValue.trim() === (original ?? '').trim();
    return (
      !same(draft.name, profile.name) ||
      !same(draft.username, profile.username) ||
      !same(draft.profileImage, profile.profileImage)
    );
  }, [profile, draft]);

  useEffect(() => {
    const controller = new AbortController();

    fetchProfile({ signal: controller.signal })
      .then((loaded) => {
        if (controller.signal.aborted) return;
        setState({ key: requestKey, profile: loaded, error: '' });
        setDraft({
          name: loaded.name ?? '',
          username: loaded.username ?? '',
          profileImage: loaded.profileImage ?? '',
        });
      })
      .catch((error) => {
        if (controller.signal.aborted) return;
        if (error.response?.status === 401) {
          logout();
          return;
        }
        setState({ key: requestKey, profile: null, error: getApiErrorMessage(error) });
      });

    return () => controller.abort();
  }, [requestKey, logout]);

  const handleDraftChange = (field) => (event) => {
    const { value } = event.target;
    setDraft((current) => ({ ...current, [field]: value }));
    setProfileFieldErrors((current) => {
      if (!current[field]) return current;
      const next = { ...current };
      delete next[field];
      return next;
    });
  };

  const handleProfileSubmit = async (event) => {
    event.preventDefault();
    if (savingProfileRef.current || !draft) return;

    const errors = {};
    const trimmedName = draft.name.trim();
    if (trimmedName === '') {
      errors.name = 'Name is required';
    } else if (trimmedName.length > NAME_MAX) {
      errors.name = `Name must not exceed ${NAME_MAX} characters`;
    }

    const trimmedUsername = draft.username.trim();
    if (trimmedUsername === '') {
      errors.username = 'Username is required';
    } else if (trimmedUsername.length < USERNAME_MIN || trimmedUsername.length > USERNAME_MAX) {
      errors.username = `Username must be between ${USERNAME_MIN} and ${USERNAME_MAX} characters`;
    }

    const trimmedImage = draft.profileImage.trim();
    if (trimmedImage.length > IMAGE_MAX) {
      errors.profileImage = `Profile image URL must not exceed ${IMAGE_MAX} characters`;
    }

    if (Object.keys(errors).length > 0) {
      setProfileFieldErrors(errors);
      return;
    }

    setProfileFieldErrors({});
    setProfileFormError('');
    setNotice(null);
    savingProfileRef.current = true;
    setSavingProfile(true);

    try {
      const updated = await updateProfile({
        name: trimmedName,
        username: trimmedUsername,
        profileImage: trimmedImage === '' ? null : trimmedImage,
      });
      setProfileFieldErrors({});
      setState((current) => ({ ...current, profile: updated }));
      setDraft({
        name: updated.name ?? '',
        username: updated.username ?? '',
        profileImage: updated.profileImage ?? '',
      });
      setNotice({ tone: 'success', message: 'Profile updated.' });
      // Keep the navbar/session identity in sync; the page already shows the
      // confirmed response, so a failed sync is silently retried on next visit.
      refreshUser().catch(() => {});
    } catch (error) {
      if (error.response?.status === 401) {
        logout();
        return;
      }
      if (error.response?.status === 409) {
        setProfileFieldErrors({ username: getApiErrorMessage(error) });
        return;
      }
      const fieldErrors = getApiFieldErrors(error, PROFILE_FIELDS);
      if (Object.keys(fieldErrors).length > 0) {
        setProfileFieldErrors(fieldErrors);
        return;
      }
      setProfileFormError(getApiErrorMessage(error));
    } finally {
      savingProfileRef.current = false;
      setSavingProfile(false);
    }
  };

  const handlePwChange = (field) => (event) => {
    const { value } = event.target;
    setPwDraft((current) => ({ ...current, [field]: value }));
    setPwFieldErrors((current) => {
      if (!current[field]) return current;
      const next = { ...current };
      delete next[field];
      return next;
    });
  };

  const handlePasswordSubmit = async (event) => {
    event.preventDefault();
    if (savingPasswordRef.current) return;

    const errors = {};
    if (pwDraft.currentPassword.trim() === '') {
      errors.currentPassword = 'Current password is required';
    }
    const newPassword = pwDraft.newPassword;
    if (newPassword.trim() === '') {
      errors.newPassword = 'New password is required';
    } else if (newPassword.length < PASSWORD_MIN || newPassword.length > PASSWORD_MAX) {
      errors.newPassword = `New password must be between ${PASSWORD_MIN} and ${PASSWORD_MAX} characters`;
    }

    if (Object.keys(errors).length > 0) {
      setPwFieldErrors(errors);
      return;
    }

    setPwFieldErrors({});
    setPwFormError('');
    setNotice(null);
    savingPasswordRef.current = true;
    setSavingPassword(true);

    try {
      await changePassword({
        currentPassword: pwDraft.currentPassword,
        newPassword,
      });
      setPwDraft({ currentPassword: '', newPassword: '' });
      setNotice({ tone: 'success', message: 'Password updated. Use your new password next time you sign in.' });
    } catch (error) {
      if (error.response?.status === 401) {
        logout();
        return;
      }
      const fieldErrors = getApiFieldErrors(error, PASSWORD_FIELDS);
      if (Object.keys(fieldErrors).length > 0) {
        setPwFieldErrors(fieldErrors);
        return;
      }
      setPwFormError(getApiErrorMessage(error));
    } finally {
      savingPasswordRef.current = false;
      setSavingPassword(false);
    }
  };

  return (
    <section className="cm-profile">
      <div className="cm-container">
        <header className="cm-profile__header">
          <span className="cm-eyebrow">Account</span>
          <h1>Your Profile</h1>
          <p className="cm-profile__subtitle">
            Manage your account details, password and shortcuts around CustomMarket.
          </p>
        </header>

        {notice && (
          <p
            className={`cm-profile__notice is-${notice.tone}`}
            role={notice.tone === 'error' ? 'alert' : 'status'}
          >
            {notice.message}
          </p>
        )}

        {isLoading ? (
          <ProfileSkeleton />
        ) : state.error ? (
          <ProfileState tone="error" title="We couldn't load your profile" message={state.error}>
            <div className="cm-profile__state-actions">
              <Button onClick={() => setReloadKey((key) => key + 1)}>Try again</Button>
            </div>
          </ProfileState>
        ) : (
          <>
            <div className="cm-profile__identity">
              <Avatar key={profile.profileImage || 'no-image'} profile={profile} />
              <div className="cm-profile__identity-text">
                <h2>{profile.name || profile.username}</h2>
                <p>@{profile.username}</p>
                <div className="cm-profile__identity-meta">
                  <span className="cm-profile__role">{profile.role || 'USER'}</span>
                  {profile.createdAt && (
                    <span>Member since {formatDateTime(profile.createdAt)}</span>
                  )}
                </div>
              </div>
            </div>

            <div className="cm-profile__layout">
              <div className="cm-profile__forms">
                <form className="cm-profile__panel" onSubmit={handleProfileSubmit} noValidate>
                  <h2>Edit profile</h2>

                  <ProfileField
                    id="profile-name"
                    label="Full name"
                    error={profileFieldErrors.name}
                    counter={draft?.name.length ?? 0}
                    counterLimit={NAME_MAX}
                  >
                    <input
                      id="profile-name"
                      type="text"
                      value={draft?.name ?? ''}
                      onChange={handleDraftChange('name')}
                      maxLength={NAME_MAX}
                      autoComplete="name"
                      aria-invalid={Boolean(profileFieldErrors.name)}
                      aria-describedby={
                        profileFieldErrors.name ? 'profile-name-error' : undefined
                      }
                    />
                  </ProfileField>

                  <ProfileField
                    id="profile-username"
                    label="Username"
                    error={profileFieldErrors.username}
                    hint={`3–${USERNAME_MAX} characters. You also sign in with this.`}
                    counter={draft?.username.length ?? 0}
                    counterLimit={USERNAME_MAX}
                  >
                    <input
                      id="profile-username"
                      type="text"
                      value={draft?.username ?? ''}
                      onChange={handleDraftChange('username')}
                      maxLength={USERNAME_MAX}
                      autoComplete="username"
                      aria-invalid={Boolean(profileFieldErrors.username)}
                      aria-describedby={
                        profileFieldErrors.username ? 'profile-username-error' : 'profile-username-hint'
                      }
                    />
                  </ProfileField>

                  <ProfileField
                    id="profile-image"
                    label="Profile image URL"
                    error={profileFieldErrors.profileImage}
                    hint="Link to an image shown as your avatar — uploads aren't supported yet."
                  >
                    <input
                      id="profile-image"
                      type="url"
                      value={draft?.profileImage ?? ''}
                      onChange={handleDraftChange('profileImage')}
                      maxLength={IMAGE_MAX}
                      placeholder="https://example.com/avatar.png"
                      aria-invalid={Boolean(profileFieldErrors.profileImage)}
                      aria-describedby={
                        profileFieldErrors.profileImage ? 'profile-image-error' : 'profile-image-hint'
                      }
                    />
                  </ProfileField>

                  {profileFormError && (
                    <p className="cm-profile__form-error" role="alert">
                      {profileFormError}
                    </p>
                  )}

                  <div className="cm-profile__actions">
                    <Button type="submit" disabled={savingProfile || !isDirty}>
                      {savingProfile ? 'Saving…' : 'Save changes'}
                    </Button>
                  </div>
                  <p className="cm-profile__panel-note">
                    Your email address can't be changed — it's shown under Account details.
                  </p>
                </form>

                <form className="cm-profile__panel" onSubmit={handlePasswordSubmit} noValidate>
                  <h2>Change password</h2>

                  <ProfileField
                    id="profile-current-password"
                    label="Current password"
                    error={pwFieldErrors.currentPassword}
                  >
                    <input
                      id="profile-current-password"
                      type="password"
                      value={pwDraft.currentPassword}
                      onChange={handlePwChange('currentPassword')}
                      autoComplete="current-password"
                      aria-invalid={Boolean(pwFieldErrors.currentPassword)}
                      aria-describedby={
                        pwFieldErrors.currentPassword
                          ? 'profile-current-password-error'
                          : undefined
                      }
                    />
                  </ProfileField>

                  <ProfileField
                    id="profile-new-password"
                    label="New password"
                    error={pwFieldErrors.newPassword}
                    hint={`${PASSWORD_MIN}–${PASSWORD_MAX} characters.`}
                  >
                    <input
                      id="profile-new-password"
                      type="password"
                      value={pwDraft.newPassword}
                      onChange={handlePwChange('newPassword')}
                      maxLength={PASSWORD_MAX}
                      autoComplete="new-password"
                      aria-invalid={Boolean(pwFieldErrors.newPassword)}
                      aria-describedby={
                        pwFieldErrors.newPassword ? 'profile-new-password-error' : 'profile-new-password-hint'
                      }
                    />
                  </ProfileField>

                  {pwFormError && (
                    <p className="cm-profile__form-error" role="alert">
                      {pwFormError}
                    </p>
                  )}

                  <div className="cm-profile__actions">
                    <Button type="submit" disabled={savingPassword}>
                      {savingPassword ? 'Updating…' : 'Update password'}
                    </Button>
                  </div>
                </form>
              </div>

              <aside className="cm-profile__side">
                <section className="cm-profile__panel">
                  <h2>Account details</h2>
                  <dl className="cm-profile__details">
                    <div>
                      <dt>Email</dt>
                      <dd>{profile.email || '—'}</dd>
                    </div>
                    <div>
                      <dt>Role</dt>
                      <dd>{profile.role || '—'}</dd>
                    </div>
                    <div>
                      <dt>Member since</dt>
                      <dd>{formatDateTime(profile.createdAt)}</dd>
                    </div>
                    <div>
                      <dt>Last updated</dt>
                      <dd>{formatDateTime(profile.updatedAt)}</dd>
                    </div>
                  </dl>
                </section>

                <section className="cm-profile__panel">
                  <h2>Quick links</h2>
                  <ul className="cm-profile__links">
                    {QUICK_LINKS.map((link) => (
                      <li key={link.to}>
                        <Link to={link.to}>
                          <strong>{link.label}</strong>
                          <span>{link.description}</span>
                        </Link>
                      </li>
                    ))}
                  </ul>
                </section>
              </aside>
            </div>
          </>
        )}
      </div>
    </section>
  );
}

export default ProfilePage;


