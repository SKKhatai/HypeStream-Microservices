import { useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { Container } from '../components/layout/Container';
import { Button } from '../components/ui/Button';
import { Input } from '../components/ui/Input';
import { StatusAlert } from '../components/ui/StatusAlert';
import { useAuth } from '../hooks/useAuth';
import styles from './AuthPage.module.css';

export function AuthPage() {
  const [mode, setMode] = useState('login');
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [fieldErrors, setFieldErrors] = useState({});
  const [submitError, setSubmitError] = useState(null);

  const { login, register, isLoggingIn, isRegistering, sessionNotice, clearSessionNotice } =
    useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const redirectTo = location.state?.from || '/';

  const validate = () => {
    const errors = {};
    if (mode === 'register' && !name.trim()) {
      errors.name = 'Name is required';
    }
    if (!email.trim() || !email.includes('@')) {
      errors.email = 'Enter a valid email address';
    }
    if (!password || (mode === 'register' && password.length < 6)) {
      errors.password =
        mode === 'register' ? 'Password must be at least 6 characters' : 'Password is required';
    }
    setFieldErrors(errors);
    return Object.keys(errors).length === 0;
  };

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSubmitError(null);
    clearSessionNotice();

    if (!validate()) {
      return;
    }

    try {
      if (mode === 'login') {
        await login({ email: email.trim(), password });
      } else {
        await register({ name: name.trim(), email: email.trim(), password });
      }
      navigate(redirectTo, { replace: true });
    } catch (err) {
      setSubmitError(err);
    }
  };

  const switchMode = (nextMode) => {
    setMode(nextMode);
    setFieldErrors({});
    setSubmitError(null);
  };

  const isBusy = isLoggingIn || isRegistering;

  return (
    <main className={styles.page}>
      <Container>
        <div className={styles.panel}>
          <div className={styles.tabs} role="tablist" aria-label="Authentication mode">
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'login'}
              className={`${styles.tab} ${mode === 'login' ? styles.tabActive : ''}`}
              onClick={() => switchMode('login')}
            >
              Sign In
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={mode === 'register'}
              className={`${styles.tab} ${mode === 'register' ? styles.tabActive : ''}`}
              onClick={() => switchMode('register')}
            >
              Create Account
            </button>
          </div>

          <h1 className={styles.title}>
            {mode === 'login' ? 'Sign in to HypeStream' : 'Join HypeStream'}
          </h1>
          <p className={styles.subtitle}>
            {mode === 'login'
              ? 'Sign in to shop releases, save your details, and track your orders.'
              : 'Create your member account for faster drop checkout and order updates.'}
          </p>

          {sessionNotice && (
            <StatusAlert
              tone="warning"
              title="Session Expired"
              message={sessionNotice}
              className={styles.form}
            />
          )}

          <form className={styles.form} onSubmit={handleSubmit} noValidate>
            {mode === 'register' && (
              <Input
                label="Full Name"
                placeholder="Rahul Sharma"
                value={name}
                error={fieldErrors.name}
                onChange={(e) => setName(e.target.value)}
                autoComplete="name"
              />
            )}

            <Input
              label="Email"
              type="email"
              placeholder="you@example.com"
              value={email}
              error={fieldErrors.email}
              onChange={(e) => setEmail(e.target.value)}
              autoComplete="email"
            />

            <Input
              label="Password"
              type="password"
              placeholder="Minimum 6 characters"
              value={password}
              error={fieldErrors.password}
              onChange={(e) => setPassword(e.target.value)}
              autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
            />

            {submitError && (
              <StatusAlert
                tone={submitError.isRateLimited ? 'warning' : 'danger'}
                message={submitError.message}
              />
            )}

            <Button type="submit" variant="primary" size="lg" fullWidth loading={isBusy}>
              {mode === 'login' ? 'Sign In' : 'Create Account'}
            </Button>
          </form>
        </div>
      </Container>
    </main>
  );
}
