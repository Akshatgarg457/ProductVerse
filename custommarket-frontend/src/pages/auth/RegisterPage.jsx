import { useState } from 'react';
import { Link, Navigate, useLocation, useNavigate } from 'react-router-dom';
import Button from '../../components/common/Button';
import SessionLoading from '../../components/auth/SessionLoading';
import { useAuth } from '../../context/AuthContext';
import { getApiErrorMessage, getApiFieldErrors } from '../../utils/apiError';
import { getRedirectTarget } from '../../utils/redirect';
import './AuthPage.css';

const INITIAL_FORM = { name: '', email: '', username: '', password: '' };
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

function validate(form) {
  const errors = {};
  const name = form.name.trim();
  const email = form.email.trim();
  const username = form.username.trim();

  if (!name) {
    errors.name = 'Name is required';
  } else if (name.length > 100) {
    errors.name = 'Name must not exceed 100 characters';
  }

  if (!email) {
    errors.email = 'Email is required';
  } else if (!EMAIL_PATTERN.test(email)) {
    errors.email = 'Email must be valid';
  } else if (email.length > 255) {
    errors.email = 'Email must not exceed 255 characters';
  }

  if (!username) {
    errors.username = 'Username is required';
  } else if (username.length < 3 || username.length > 50) {
    errors.username = 'Username must be between 3 and 50 characters';
  }

  if (!form.password) {
    errors.password = 'Password is required';
  } else if (form.password.length < 8 || form.password.length > 72) {
    errors.password = 'Password must be between 8 and 72 characters';
  }

  return errors;
}

function RegisterPage() {
  const { register, isAuthenticated, isInitializing } = useAuth();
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
      await register({
        name: form.name.trim(),
        email: form.email.trim(),
        username: form.username.trim(),
        password: form.password,
      });
      navigate(redirectTo, { replace: true });
    } catch (error) {
      const fieldErrors = getApiFieldErrors(error, ['name', 'email', 'username', 'password']);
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
          <span className="cm-auth__aside-badge">Join CustomMarket</span>
          <h2 className="cm-auth__aside-title">One account for creating, sharing and shopping.</h2>
          <p className="cm-auth__aside-text">
            Create your free account to design custom products, publish them to the community and
            order designs you love.
          </p>
          <ul className="cm-auth__points">
            <li>Customize products in the Design Studio</li>
            <li>Share your work and gather community feedback</li>
            <li>Shop community designs and track your orders</li>
          </ul>
        </aside>

        <div className="cm-auth__card">
          <span className="cm-eyebrow">Get started</span>
          <h1 className="cm-auth__title">Create your account</h1>
          <p className="cm-auth__subtitle">
            Join CustomMarket as a creator or a shopper — one account for everything.
          </p>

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
              <label className="cm-field__label" htmlFor="register-name">
                Full name
              </label>
              <input
                id="register-name"
                name="name"
                type="text"
                className={`cm-field__input ${errors.name ? 'is-invalid' : ''}`}
                value={form.name}
                onChange={handleChange}
                autoComplete="name"
                maxLength={100}
                placeholder="Your full name"
                aria-invalid={Boolean(errors.name)}
                aria-describedby={errors.name ? 'register-name-error' : undefined}
              />
              {errors.name && (
                <p className="cm-field__error" id="register-name-error">
                  {errors.name}
                </p>
              )}
            </div>

            <div className="cm-field">
              <label className="cm-field__label" htmlFor="register-email">
                Email
              </label>
              <input
                id="register-email"
                name="email"
                type="email"
                className={`cm-field__input ${errors.email ? 'is-invalid' : ''}`}
                value={form.email}
                onChange={handleChange}
                autoComplete="email"
                maxLength={255}
                placeholder="you@example.com"
                aria-invalid={Boolean(errors.email)}
                aria-describedby={errors.email ? 'register-email-error' : undefined}
              />
              {errors.email && (
                <p className="cm-field__error" id="register-email-error">
                  {errors.email}
                </p>
              )}
            </div>

            <div className="cm-field">
              <label className="cm-field__label" htmlFor="register-username">
                Username
              </label>
              <input
                id="register-username"
                name="username"
                type="text"
                className={`cm-field__input ${errors.username ? 'is-invalid' : ''}`}
                value={form.username}
                onChange={handleChange}
                autoComplete="username"
                maxLength={50}
                placeholder="3–50 characters"
                aria-invalid={Boolean(errors.username)}
                aria-describedby={errors.username ? 'register-username-error' : undefined}
              />
              {errors.username && (
                <p className="cm-field__error" id="register-username-error">
                  {errors.username}
                </p>
              )}
            </div>

            <div className="cm-field">
              <label className="cm-field__label" htmlFor="register-password">
                Password
              </label>
              <div className="cm-field__control">
                <input
                  id="register-password"
                  name="password"
                  type={showPassword ? 'text' : 'password'}
                  className={`cm-field__input ${errors.password ? 'is-invalid' : ''}`}
                  value={form.password}
                  onChange={handleChange}
                  autoComplete="new-password"
                  maxLength={72}
                  placeholder="At least 8 characters"
                  aria-invalid={Boolean(errors.password)}
                  aria-describedby={errors.password ? 'register-password-error' : undefined}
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
                <p className="cm-field__error" id="register-password-error">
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
                  Creating account…
                </>
              ) : (
                'Create account'
              )}
            </Button>
          </form>

          <p className="cm-auth__switch">
            Already have an account?{' '}
            <Link to="/login" state={fromState}>
              Sign in
            </Link>
          </p>
        </div>
      </div>
    </section>
  );
}

export default RegisterPage;
