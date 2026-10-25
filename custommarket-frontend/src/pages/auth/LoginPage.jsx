import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import Button from '../../components/common/Button';
import SessionLoading from '../../components/auth/SessionLoading';
import { useAuth } from '../../context/AuthContext';
import { getApiErrorMessage, getApiFieldErrors } from '../../utils/apiError';
import { getRedirectTarget } from '../../utils/redirect';
import './AuthPage.css';

const INITIAL_FORM = { emailOrUsername: '', password: '' };

function validate(form) {
  const errors = {};

  if (!form.emailOrUsername.trim()) {
    errors.emailOrUsername = 'Email or username is required';
  }
  if (!form.password) {
    errors.password = 'Password is required';
  }

  return errors;
}

function LoginPage() {
  const { login, isAuthenticated, isInitializing } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();

  const [form, setForm] = useState(INITIAL_FORM);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [showPassword, setShowPassword] = useState(false);

  const redirectTo = getRedirectTarget(location.state?.from);
  const fromState = location.state?.from ? { from: location.state.from } : undefined;

  const handleChange = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
    setErrors((current) => ({ ...current, [name]: undefined }));
    setFormError('');
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    const nextErrors = validate(form);
    setErrors(nextErrors);
    setFormError('');

    if (Object.keys(nextErrors).length > 0) {
      return;
    }

    setSubmitting(true);
    try {
      await login({
        emailOrUsername: form.emailOrUsername.trim(),
        password: form.password,
      });
      navigate(redirectTo, { replace: true });
    } catch (error) {
      const fieldErrors = getApiFieldErrors(error, ['emailOrUsername', 'password']);
      if (Object.keys(fieldErrors).length > 0) {
        setErrors(fieldErrors);
      } else {
        setFormError(getApiErrorMessage(error));
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (isInitializing) {
    return <SessionLoading />;
  }

  if (isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  return (
    <section className="cm-auth">
      <div className="cm-container cm-auth__grid">
        <aside className="cm-auth__aside" aria-hidden="true">
          <span className="cm-auth__aside-badge">CustomMarket account</span>
          <h2 className="cm-auth__aside-title">
            Your designs, orders and community — in one place.
          </h2>
          <p className="cm-auth__aside-text">
            Sign in to publish designs, keep track of every order and pick up right where you left
            off.
          </p>
          <ul className="cm-auth__points">
            <li>Save and publish designs from the Design Studio</li>
            <li>Follow orders from checkout to delivery</li>
            <li>Like, comment and remix community creations</li>
          </ul>
        </aside>

        <div className="cm-auth__card">
          <span className="cm-eyebrow">Welcome back</span>
          <h1 className="cm-auth__title">Sign in</h1>
          <p className="cm-auth__subtitle">Use your username or email address to continue.</p>

          {formError && (
            <div className="cm-auth__alert" role="alert">
              <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                <circle cx="12" cy="12" r="9" />
                <path d="M12 7.5v5M12 16.2v.3" strokeLinecap="round" />
              </svg>
              <span>{formError}</span>
            </div>
          )}

          <form className="cm-auth__form" onSubmit={handleSubmit} noValidate>
            <div className="cm-field">
              <label className="cm-field__label" htmlFor="login-identifier">
                Email or username
              </label>
              <input
                id="login-identifier"
                name="emailOrUsername"
                type="text"
                className={`cm-field__input ${errors.emailOrUsername ? 'is-invalid' : ''}`}
                value={form.emailOrUsername}
                onChange={handleChange}
                autoComplete="username"
                placeholder="you@example.com or your username"
                aria-invalid={Boolean(errors.emailOrUsername)}
                aria-describedby={errors.emailOrUsername ? 'login-identifier-error' : undefined}
              />
              {errors.emailOrUsername && (
                <p className="cm-field__error" id="login-identifier-error">
                  {errors.emailOrUsername}
                </p>
              )}
            </div>

            <div className="cm-field">
              <label className="cm-field__label" htmlFor="login-password">
                Password
              </label>
              <div className="cm-field__control">
                <input
                  id="login-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  className={`cm-field__input ${errors.password ? 'is-invalid' : ''}`}
                  value={form.password}
                  onChange={handleChange}
                  autoComplete="current-password"
                  placeholder="Your password"
                  aria-invalid={Boolean(errors.password)}
                  aria-describedby={errors.password ? 'login-password-error' : undefined}
                />
                <button
                  type="button"
                  className="cm-field__toggle"
                  onClick={() => setShowPassword((visible) => !visible)}
                  aria-label={showPassword ? 'Hide password' : 'Show password'}
                >
                  {showPassword ? (
                    <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                      <path d="M4 4l16 16M10.6 6.1A9.9 9.9 0 0 1 12 6c6 0 9.5 6 9.5 6a17.6 17.6 0 0 1-3 3.6M6.3 6.9C4 8.6 2.5 12 2.5 12S6 18 12 18c1.5 0 2.8-.4 4-1M9.9 9.9a3 3 0 0 0 4.2 4.2" strokeLinecap="round" strokeLinejoin="round" />
                    </svg>
                  ) : (
                    <svg viewBox="0 0 24 24" width="19" height="19" fill="none" stroke="currentColor" strokeWidth="1.8" aria-hidden="true">
                      <path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12Z" strokeLinejoin="round" />
                      <circle cx="12" cy="12" r="3" />
                    </svg>
                  )}
                </button>
              </div>
              {errors.password && (
                <p className="cm-field__error" id="login-password-error">
                  {errors.password}
                </p>
              )}
            </div>

            <Button
              type="submit"
              variant="primary"
              size="lg"
              className="cm-auth__submit"
              disabled={submitting}
            >
              {submitting ? (
                <>
                  <span className="cm-auth__spinner" aria-hidden="true" />
                  Signing in…
                </>
              ) : (
                'Sign in'
              )}
            </Button>
          </form>

          <p className="cm-auth__switch">
            New to CustomMarket?{' '}
            <Link to="/register" state={fromState}>
              Create an account
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
}

export default LoginPage;
