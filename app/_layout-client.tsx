'use client';

import { useEffect, useState, ReactNode } from 'react';
import Link from 'next/link';
import { UserProfile } from '@/lib/types';
import { ChatbotWidget } from '@/components/ChatbotWidget';

const DEFAULT_GUEST_PROFILE: UserProfile = {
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
  interests: [],
};

export function LayoutClient({ children }: { children: ReactNode }) {
  const [profile, setProfile] = useState<UserProfile>(DEFAULT_GUEST_PROFILE);

  useEffect(() => {
    const loadProfile = () => {
      const stored = localStorage.getItem('soochai_profile');
      if (stored) {
        try {
          setProfile(JSON.parse(stored));
        } catch {
          // Ignore parse errors
        }
      }
    };

    loadProfile();

    window.addEventListener('storage', loadProfile);
    window.addEventListener('soochai_profile_updated', loadProfile);

    return () => {
      window.removeEventListener('storage', loadProfile);
      window.removeEventListener('soochai_profile_updated', loadProfile);
    };
  }, []);

  return (
    <body className="min-h-full flex flex-col bg-[var(--background)] text-[var(--text-primary)]">
      <div className="flex-1 flex flex-col">{children}</div>

      {/* Dark Footer Band per DESIGN.md */}
      <footer className="mt-16 bg-[#0e0f0c] text-[#e8ebe6] py-12 px-4 sm:px-6 lg:px-8 border-t border-[#262920]">
        <div className="mx-auto max-w-[1200px] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-6">
          <div>
            <div className="flex items-center gap-2.5 mb-2">
              <span className="inline-flex h-7 w-7 items-center justify-center rounded-full bg-[#9fe870] text-[#0e0f0c] font-black text-xs">
                S
              </span>
              <span className="text-lg font-black tracking-tight text-white">
                SuchakAI
              </span>
            </div>
            <p className="text-sm text-[#a6aba2] max-w-md">
              Personalized Indian government scheme discovery powered by deterministic eligibility matching and Gemini AI reasoning.
            </p>
          </div>

          <div className="flex flex-wrap items-center gap-6 text-sm font-semibold">
            <Link href="/dashboard" className="text-[#e8ebe6] hover:text-[#9fe870] transition-colors">
              Dashboard
            </Link>
            <Link href="/search" className="text-[#e8ebe6] hover:text-[#9fe870] transition-colors">
              Opportunities
            </Link>
            <Link href="/onboarding" className="text-[#e8ebe6] hover:text-[#9fe870] transition-colors">
              Citizen Profile
            </Link>
            <Link href="/auth" className="text-[#9fe870] hover:text-[#cdffad] transition-colors">
              Sign In
            </Link>
          </div>
        </div>
      </footer>

      <ChatbotWidget currentProfile={profile} />
    </body>
  );
}
