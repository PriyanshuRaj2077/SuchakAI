'use client';

import React, { useState, Suspense } from 'react';
import Link from 'next/link';
import { useSearchParams, useRouter } from 'next/navigation';
import { Navbar } from '@/components/Navbar';
import { Compass, AlertCircle, Loader2, ShieldCheck } from 'lucide-react';
import { createClient } from '@/lib/supabase/client';

function AuthPageInner() {
  const [loading, setLoading] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');
  const searchParams = useSearchParams();
  const displayError = errorMsg || (searchParams.get('error') === 'auth_failed' ? 'Google sign-in failed. Please try again.' : '');

  const router = useRouter();

  const handleGuestLogin = () => {
    document.cookie = 'suchakai_guest_session=true; path=/; max-age=604800; SameSite=Lax';
    if (!localStorage.getItem('soochai_profile')) {
      const demoProfile = {
        name: 'Citizen',
        age: 24,
        gender: 'all',
        state: 'Maharashtra',
        category: 'General',
        occupation: 'job_seeker',
        education: 'undergraduate',
        annualIncome: 250000,
        isRural: false,
        hasDisability: false,
        interests: ['Education & Learning', 'Skill & Employment'],
      };
      localStorage.setItem('soochai_profile', JSON.stringify(demoProfile));
      if (typeof window !== 'undefined') {
        window.dispatchEvent(new Event('soochai_profile_updated'));
      }
    }
    router.push('/dashboard');
  };

  const handleGoogleSignIn = async () => {
    setErrorMsg('');
    setLoading(true);
    try {
      const supabase = createClient();
      const redirectUrl = `${window.location.origin}/api/auth/callback`;
      const { error } = await supabase.auth.signInWithOAuth({
        provider: 'google',
        options: {
          redirectTo: redirectUrl,
          queryParams: {
            access_type: 'offline',
            prompt: 'consent',
          },
        },
      });

      if (error) {
        setErrorMsg(error.message);
        setLoading(false);
      }
    } catch (err: unknown) {
      const msg = err instanceof Error ? err.message : 'Authentication service error';
      setErrorMsg(msg);
      setLoading(false);
    }
  };

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--text-primary)] flex flex-col transition-colors duration-200">
      <Navbar />

      <main className="flex-1 flex items-center justify-center px-4 py-12">
        <div className="w-full max-w-md wise-card p-8">

          <div className="text-center mb-8">
            <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-[var(--accent-burple-badge-bg)] text-[var(--accent-burple-text)] mb-4">
              <Compass className="h-6 w-6" />
            </div>
            <h1 className="text-3xl font-black text-[var(--text-primary)] tracking-tight">
              Welcome to Suchak<span className="text-[var(--accent-burple)]">AI</span>
            </h1>
            <p className="text-sm text-[var(--text-secondary)] mt-2">
              Sign in to access your personalized scheme dashboard and saved benefits
            </p>
          </div>

          {displayError && (
            <div className="mb-5 rounded-2xl bg-[var(--negative-surface)] p-4 border border-[var(--negative-border)] flex items-start gap-2 text-xs text-[var(--negative-text)]">
              <AlertCircle className="h-4 w-4 shrink-0 mt-0.5" />
              <span>{displayError}</span>
            </div>
          )}

          <div className="mb-6 wise-card-green p-4">
            <div className="flex items-center gap-2 mb-1.5">
              <ShieldCheck className="h-4 w-4 text-[var(--accent-parrot)] shrink-0" />
              <span className="text-xs font-semibold text-[var(--text-primary)]">Secure Sign-In</span>
            </div>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed">
              We use Google OAuth — your password is never shared with SuchakAI. Your data is
              protected and we only access your name and email.
            </p>
          </div>

          <button
            onClick={handleGoogleSignIn}
            disabled={loading}
            id="google-signin-btn"
            className="w-full wise-btn-tertiary flex items-center justify-center gap-3 py-3 px-5 text-sm disabled:opacity-50"
          >
            {loading ? (
              <>
                <Loader2 className="h-5 w-5 animate-spin text-[var(--text-muted)]" />
                <span>Redirecting to Google...</span>
              </>
            ) : (
              <>
                <svg className="h-5 w-5 shrink-0" viewBox="0 0 24 24" aria-hidden="true">
                  <path
                    d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                    fill="#4285F4"
                  />
                  <path
                    d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                    fill="#34A853"
                  />
                  <path
                    d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
                    fill="#FBBC05"
                  />
                  <path
                    d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
                    fill="#EA4335"
                  />
                </svg>
                <span>Continue with Google</span>
              </>
            )}
          </button>

          <div className="my-5 flex items-center gap-3">
            <div className="flex-1 h-px bg-[var(--border-subtle)]" />
            <span className="text-xs text-[var(--text-muted)]">or</span>
            <div className="flex-1 h-px bg-[var(--border-subtle)]" />
          </div>

          <button
            onClick={handleGuestLogin}
            type="button"
            className="w-full wise-btn-primary flex items-center justify-center gap-2 py-3 px-5 text-sm"
          >
            <span>Instant Demo Access (Explore as Guest)</span>
          </button>

          <div className="mt-4 text-center">
            <Link
              href="/onboarding"
              onClick={() => {
                document.cookie = 'suchakai_guest_session=true; path=/; max-age=604800; SameSite=Lax';
              }}
              className="text-xs font-semibold text-[var(--accent-burple-text)] hover:underline transition-colors"
            >
              Set up a Custom Profile (No login required)
            </Link>
          </div>

          <div className="mt-5 p-3 rounded-xl bg-[var(--card-subtle)] text-[11px] text-[var(--text-muted)] text-center leading-relaxed">
            <strong>Deploy Note:</strong> If Google sign-in redirects to localhost on your live site, add{' '}
            <code className="text-[var(--text-primary)] font-semibold">https://suchakai.vercel.app/**</code> to your Supabase <em>Allowed Redirect URLs</em>.
          </div>
        </div>
      </main>
    </div>
  );
}

export default function AuthPage() {
  return (
    <Suspense fallback={null}>
      <AuthPageInner />
    </Suspense>
  );
}
