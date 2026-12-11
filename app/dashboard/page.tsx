'use client';

import React, { useState, useEffect, useMemo } from 'react';
import Link from 'next/link';
import { Navbar } from '@/components/Navbar';
import { SchemeCard } from '@/components/SchemeCard';
import { UserProfile } from '@/lib/types';
import { SEED_SCHEMES } from '@/lib/data/seed-schemes';
import { rankSchemesForProfile } from '@/lib/matching';
import { createClient } from '@/lib/supabase/client';
import {
  Sparkles,
  ArrowUpRight,
  SlidersHorizontal,
  TrendingUp,
  ShieldCheck,
  ChevronRight,
  ExternalLink,
} from 'lucide-react';

const DEFAULT_CITIZEN_PROFILE: UserProfile = {
  name: 'Citizen',
  age: 23,
  gender: 'all',
  state: 'Maharashtra',
  category: 'OBC',
  occupation: 'student',
  education: 'undergraduate',
  annualIncome: 200000,
  isRural: false,
  hasDisability: false,
  interests: ['Higher Education Scholarships', 'Skill Training & Employment']
};

export default function DashboardPage() {
  const [profile, setProfile] = useState<UserProfile>(DEFAULT_CITIZEN_PROFILE);
  const [searchQuery] = useState('');
  const [selectedCategory] = useState<string>('all');
  const [activeTab, setActiveTab] = useState<'all' | 'central' | 'state'>('all');
  const [savedSchemeIds, setSavedSchemeIds] = useState<string[]>([]);
  const [showAll, setShowAll] = useState(false);

  useEffect(() => {
    const loadProfile = async () => {
      try {
        const supabase = createClient();
        const { data: { user } } = await supabase.auth.getUser();
        if (user) {
          const { data: dbProfile } = await supabase
            .from('profiles')
            .select('*')
            .eq('id', user.id)
            .single();
          if (dbProfile) {
            const mapped: UserProfile = {
              name: dbProfile.full_name || user.user_metadata?.name || 'Citizen',
              age: dbProfile.age ?? 23,
              gender: dbProfile.gender ?? 'all',
              state: dbProfile.state ?? 'Maharashtra',
              category: dbProfile.category ?? 'General',
              occupation: dbProfile.occupation ?? 'student',
              education: dbProfile.education_level ?? 'undergraduate',
              annualIncome: dbProfile.annual_income ?? 200000,
              isRural: dbProfile.is_rural ?? false,
              hasDisability: dbProfile.has_disability ?? false,
              interests: dbProfile.interests ?? [],
            };
            setProfile(mapped);
            localStorage.setItem('soochai_profile', JSON.stringify(mapped));
            return;
          }
        }
      } catch {
        // Supabase unavailable — fall through to localStorage
      }
      const stored = localStorage.getItem('soochai_profile');
      if (stored) { try { setProfile(JSON.parse(stored)); } catch {} }
    };
    loadProfile();
    Promise.resolve().then(() => {
      const saved = localStorage.getItem('soochai_saved');
      if (saved) { try { setSavedSchemeIds(JSON.parse(saved)); } catch {} }
    });
  }, []);

  const handleToggleBookmark = (schemeId: string) => {
    const updated = savedSchemeIds.includes(schemeId)
      ? savedSchemeIds.filter(id => id !== schemeId)
      : [...savedSchemeIds, schemeId];
    setSavedSchemeIds(updated);
    localStorage.setItem('soochai_saved', JSON.stringify(updated));
  };

  const rankedResults = useMemo(() => {
    return rankSchemesForProfile(SEED_SCHEMES, profile);
  }, [profile]);

  const eligibleSchemes = useMemo(() => {
    return rankedResults.filter(r => r.isEligible);
  }, [rankedResults]);

  const topScheme = eligibleSchemes[0] || rankedResults[0];

  const eduCount = useMemo(() => rankedResults.filter(r => r.scheme.categoryTag === 'Education & Learning' && r.isEligible).length, [rankedResults]);
  const msmeCount = useMemo(() => rankedResults.filter(r => r.scheme.categoryTag === 'Business & Entrepreneurship' && r.isEligible).length, [rankedResults]);
  const agriCount = useMemo(() => rankedResults.filter(r => r.scheme.categoryTag === 'Agriculture & Rural' && r.isEligible).length, [rankedResults]);
  const socialCount = useMemo(() => rankedResults.filter(r => r.scheme.categoryTag === 'Social Welfare & Empowerment' && r.isEligible).length, [rankedResults]);

  const filteredSchemes = useMemo(() => {
    return rankedResults.filter(item => {
      const s = item.scheme;
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const match = s.name.toLowerCase().includes(q) || s.description.toLowerCase().includes(q) || s.ministry.toLowerCase().includes(q);
        if (!match) return false;
      }
      if (activeTab === 'central' && s.level !== 'central') return false;
      if (activeTab === 'state' && s.level !== 'state') return false;
      if (selectedCategory !== 'all' && s.categoryTag !== selectedCategory) return false;
      return true;
    });
  }, [rankedResults, searchQuery, activeTab, selectedCategory]);

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--text-primary)] flex flex-col transition-colors duration-200">
      <Navbar currentProfile={profile} />

      <main className="mx-auto w-full max-w-[1200px] px-4 sm:px-6 py-8 sm:py-12 flex-1 space-y-8">

        {/* HERO BAND: Sage Canvas + Weight-900 Display Headline + White Stats & Dark Feature Card */}
        <section className="space-y-8">
          <div className="flex flex-col lg:flex-row lg:items-end justify-between gap-6">
            <div className="max-w-2xl">
              <div className="wise-badge-positive inline-flex items-center gap-1.5 px-3 py-1 text-xs font-semibold mb-4">
                <span className="w-2 h-2 rounded-full bg-[#2ead4b]" />
                <span>Match Index {topScheme?.matchScore || 92}% · Live Deterministic Radar</span>
              </div>
              <h1 className="wise-display text-4xl sm:text-5xl lg:text-[64px] text-[var(--text-primary)] uppercase">
                EVERY SCHEME YOU QUALIFY FOR.
              </h1>
              <p className="text-base sm:text-lg text-[var(--text-secondary)] mt-4 leading-relaxed">
                Matched for <strong className="font-semibold text-[var(--text-primary)]">{profile.name}</strong> in{' '}
                <strong className="font-semibold text-[var(--text-primary)]">{profile.state}</strong> ({profile.occupation.replace('_', ' ')}).
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-3 shrink-0">
              <Link
                href="/onboarding"
                className="wise-btn-tertiary px-5 py-3 text-sm inline-flex items-center gap-2"
              >
                <SlidersHorizontal className="h-4 w-4" />
                <span>Edit Profile</span>
              </Link>
              <Link
                href="/search"
                className="wise-btn-primary px-6 py-3 text-sm inline-flex items-center gap-2"
              >
                <span>Explore Catalog</span>
                <ArrowUpRight className="h-4 w-4" />
              </Link>
            </div>
          </div>

          {/* Bento Split: Left White Cards + Right Polarity-Flipped Dark Feature Card */}
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">

            {/* Left 5 Cols: White Cards on Sage Canvas */}
            <div className="lg:col-span-5 flex flex-col justify-between gap-4">
              <div className="wise-card p-6">
                <span className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
                  Total Matched Opportunities
                </span>
                <div className="flex items-baseline gap-3 mt-2">
                  <span className="text-4xl font-black tracking-tight text-[var(--text-primary)]">
                    {eligibleSchemes.length} Schemes
                  </span>
                  <span className="wise-badge-positive inline-flex items-center gap-1 px-2.5 py-0.5 text-xs font-semibold">
                    <TrendingUp className="h-3 w-3" />
                    <span>Eligible</span>
                  </span>
                </div>
                <p className="text-xs text-[var(--text-secondary)] mt-2">
                  Ranked out of {SEED_SCHEMES.length} central and state welfare programs.
                </p>
              </div>

              {/* 4 Mini White Cards */}
              <div className="grid grid-cols-2 gap-4">
                <div className="wise-card p-5">
                  <div className="flex items-center gap-2 text-xs text-[var(--text-secondary)] font-semibold mb-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-[#9fe870]" />
                    <span>Education</span>
                  </div>
                  <div className="text-xl font-semibold text-[var(--text-primary)]">
                    {eduCount} Available
                  </div>
                </div>

                <div className="wise-card p-5">
                  <div className="flex items-center gap-2 text-xs text-[var(--text-secondary)] font-semibold mb-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-[#ffc091]" />
                    <span>Business / Loans</span>
                  </div>
                  <div className="text-xl font-semibold text-[var(--text-primary)]">
                    {msmeCount} Available
                  </div>
                </div>

                <div className="wise-card p-5">
                  <div className="flex items-center gap-2 text-xs text-[var(--text-secondary)] font-semibold mb-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-[#38c8ff]" />
                    <span>Agriculture</span>
                  </div>
                  <div className="text-xl font-semibold text-[var(--text-primary)]">
                    {agriCount} Available
                  </div>
                </div>

                <div className="wise-card p-5">
                  <div className="flex items-center gap-2 text-xs text-[var(--text-secondary)] font-semibold mb-1.5">
                    <span className="w-2.5 h-2.5 rounded-full bg-[#2ead4b]" />
                    <span>Social Welfare</span>
                  </div>
                  <div className="text-xl font-semibold text-[var(--text-primary)]">
                    {socialCount} Available
                  </div>
                </div>
              </div>
            </div>

            {/* Right 7 Cols: Polarity-Flipped Dark Feature Card (#0e0f0c bg, #9fe870 accent) */}
            {topScheme && (
              <div className="lg:col-span-7 wise-card-dark p-6 sm:p-8 flex flex-col justify-between relative overflow-hidden">
                <div>
                  <div className="flex flex-wrap items-center justify-between gap-2 text-xs mb-4">
                    <span className="font-semibold uppercase tracking-wider text-[#e8ebe6]/75">
                      Top Ranked Opportunity · Priority #1
                    </span>
                    <span className="inline-flex items-center gap-1.5 rounded-full bg-[#9fe870]/15 border border-[#9fe870]/40 px-3 py-1 font-semibold text-[#9fe870]">
                      <Sparkles className="h-3.5 w-3.5" />
                      <span>{topScheme.matchScore}% Match Score</span>
                    </span>
                  </div>

                  <h2 className="text-2xl sm:text-3xl font-black tracking-tight text-[#9fe870] mb-2 leading-tight">
                    {topScheme.scheme.name}
                  </h2>
                  <p className="text-sm text-[#e8ebe6]/85 line-clamp-2 leading-relaxed">
                    {topScheme.scheme.description}
                  </p>
                </div>

                <div className="my-6 rounded-2xl bg-white/10 border border-white/15 p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                  <div>
                    <span className="text-xs text-[#e8ebe6]/70 block font-semibold">Why It Matched You</span>
                    <p className="text-sm font-normal text-white mt-1">{topScheme.whyItMatches}</p>
                  </div>
                  <div className="shrink-0 sm:text-right">
                    <span className="text-xs text-[#e8ebe6]/70 block">Benefit Value</span>
                    <span className="text-sm font-semibold text-[#9fe870]">
                      {topScheme.scheme.benefitAmount || topScheme.scheme.benefits[0]}
                    </span>
                  </div>
                </div>

                <div className="flex flex-wrap items-center justify-between gap-3 pt-2">
                  <div className="flex items-center gap-2 text-xs text-[#e8ebe6]/80">
                    <ShieldCheck className="h-4 w-4 text-[#9fe870]" />
                    <span>Verified {topScheme.scheme.lastVerifiedDate}</span>
                  </div>

                  <div className="flex items-center gap-3">
                    <Link
                      href={`/scheme/${topScheme.scheme.id}`}
                      className="px-5 py-2.5 rounded-[24px] border border-white/30 text-white text-sm font-semibold hover:bg-white/10 transition-colors"
                    >
                      Full Details
                    </Link>
                    <a
                      href={topScheme.scheme.officialUrl}
                      target="_blank"
                      rel="noopener noreferrer"
                      className="wise-btn-primary px-5 py-2.5 text-sm inline-flex items-center gap-1.5"
                    >
                      <span>Apply Official</span>
                      <ExternalLink className="h-4 w-4" />
                    </a>
                  </div>
                </div>
              </div>
            )}
          </div>
        </section>

        {/* FAST EXPLORE WATCHLIST STRIP */}
        <section className="wise-card p-4 sm:px-6 flex flex-wrap items-center justify-between gap-4">
          <span className="text-xs font-semibold text-[var(--text-muted)] uppercase tracking-wider">
            Fast Explore
          </span>

          <div className="flex-1 flex items-center gap-2.5 overflow-x-auto py-1">
            {[
              { label: 'Post-Matric SC', tag: '100% Tuition', color: '#2ead4b', id: 'post-matric-sc-02' },
              { label: 'PM-KISAN', tag: '₹6,000/yr', color: '#9fe870', id: 'pm-kisan-01' },
              { label: 'PMMY Mudra', tag: '₹20L Loan', color: '#ffc091', id: 'pm-mudra-yojana-03' },
              { label: 'Ayushman Bharat', tag: '₹5L Health', color: '#38c8ff', id: 'ayushman-bharat-pmjay-05' },
              { label: 'Atal Pension', tag: '₹5,000/mo', color: '#163300', id: 'atal-pension-yojana-13' }
            ].map(item => (
              <Link
                key={item.id}
                href={`/scheme/${item.id}`}
                className="flex items-center gap-2 px-4 py-2 rounded-full bg-[var(--card-subtle)] hover:bg-[var(--border-subtle)] transition-colors shrink-0 text-xs"
              >
                <span className="w-2 h-2 rounded-full" style={{ backgroundColor: item.color }} />
                <span className="font-semibold text-[var(--text-primary)]">{item.label}</span>
                <span className="text-[11px] text-[var(--text-muted)]">{item.tag}</span>
              </Link>
            ))}
          </div>

          <Link
            href="/search"
            className="flex h-9 w-9 items-center justify-center rounded-full bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)] shrink-0"
            aria-label="Browse full catalog"
          >
            <ChevronRight className="h-4 w-4" />
          </Link>
        </section>

        {/* 3-COLUMN ANALYTICS & DIGEST */}
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-stretch">
          <div className="lg:col-span-5 wise-card p-6 flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between mb-4">
                <h3 className="text-base font-semibold text-[var(--text-primary)]">Scheme Category Weight</h3>
                <span className="text-xs text-[var(--text-muted)] font-semibold">{SEED_SCHEMES.length} Programs</span>
              </div>

              <div className="grid grid-cols-4 gap-3 items-end h-36 pt-4 pb-2 border-b border-[var(--border-subtle)]">
                <div className="flex flex-col items-center gap-1.5 h-full justify-end">
                  <span className="text-[11px] font-semibold text-[var(--text-primary)]">{Math.round((eduCount / (eligibleSchemes.length || 1)) * 100)}%</span>
                  <div className="w-full bg-[#9fe870] rounded-xl" style={{ height: `${Math.max(15, Math.min(100, (eduCount / (eligibleSchemes.length || 1)) * 100))}%` }} />
                  <span className="text-xs text-[var(--text-secondary)]">Edu</span>
                </div>
                <div className="flex flex-col items-center gap-1.5 h-full justify-end">
                  <span className="text-[11px] font-semibold text-[var(--text-primary)]">{Math.round((agriCount / (eligibleSchemes.length || 1)) * 100)}%</span>
                  <div className="w-full bg-[#2ead4b] rounded-xl" style={{ height: `${Math.max(15, Math.min(100, (agriCount / (eligibleSchemes.length || 1)) * 100))}%` }} />
                  <span className="text-xs text-[var(--text-secondary)]">Agri</span>
                </div>
                <div className="flex flex-col items-center gap-1.5 h-full justify-end">
                  <span className="text-[11px] font-semibold text-[var(--text-primary)]">{Math.round((msmeCount / (eligibleSchemes.length || 1)) * 100)}%</span>
                  <div className="w-full bg-[#ffc091] rounded-xl" style={{ height: `${Math.max(15, Math.min(100, (msmeCount / (eligibleSchemes.length || 1)) * 100))}%` }} />
                  <span className="text-xs text-[var(--text-secondary)]">MSME</span>
                </div>
                <div className="flex flex-col items-center gap-1.5 h-full justify-end">
                  <span className="text-[11px] font-semibold text-[var(--text-primary)]">{Math.round((socialCount / (eligibleSchemes.length || 1)) * 100)}%</span>
                  <div className="w-full bg-[#38c8ff] rounded-xl" style={{ height: `${Math.max(15, Math.min(100, (socialCount / (eligibleSchemes.length || 1)) * 100))}%` }} />
                  <span className="text-xs text-[var(--text-secondary)]">Social</span>
                </div>
              </div>
            </div>

            <div className="pt-3 text-xs text-[var(--text-secondary)] flex items-center justify-between">
              <span>Dynamic eligibility weighting</span>
              <span className="font-semibold text-[var(--accent-parrot-text)]">Active</span>
            </div>
          </div>

          <div className="lg:col-span-3 wise-card-green p-6 flex flex-col justify-between">
            <div className="flex items-center justify-between mb-2">
              <span className="text-xs font-semibold text-[var(--accent-parrot-text)]">Citizen Eligibility</span>
              <Link href="/onboarding" className="text-[var(--text-primary)] hover:opacity-75">
                <ArrowUpRight className="h-4 w-4" />
              </Link>
            </div>

            <div className="my-auto py-3 text-center">
              <div className="text-4xl font-black text-[var(--text-primary)] tracking-tight">
                {eligibleSchemes.length} <span className="text-[var(--text-secondary)] text-xl font-semibold">/ {SEED_SCHEMES.length}</span>
              </div>
              <p className="text-xs text-[var(--text-secondary)] mt-2">Verified directly from gazette notices</p>
            </div>

            <div className="pt-3 border-t border-[var(--accent-parrot-badge-border)] text-xs text-[var(--text-secondary)] text-center">
              Profile: <strong className="text-[var(--text-primary)]">{profile.name}</strong>
            </div>
          </div>

          <div className="lg:col-span-4 wise-card p-6 flex flex-col justify-between">
            <div>
              <div className="flex items-center justify-between mb-3">
                <div className="flex items-center gap-1.5 text-xs font-semibold text-[var(--text-primary)] uppercase tracking-wider">
                  <Sparkles className="h-3.5 w-3.5 text-[var(--accent-parrot)]" />
                  <span>Public Policy Digest</span>
                </div>
                <ArrowUpRight className="h-4 w-4 text-[var(--text-muted)]" />
              </div>

              <p className="text-sm text-[var(--text-secondary)] leading-relaxed">
                National welfare allocations exceeded <strong className="text-[var(--text-primary)]">₹4.18 Lakh Crore</strong> in the current budget. DBT mandates require active <strong className="text-[var(--text-primary)]">Aadhaar-seeded bank accounts</strong> for direct payouts.
              </p>
            </div>

            <div className="pt-4 border-t border-[var(--border-subtle)] flex items-center justify-between text-xs text-[var(--text-secondary)]">
              <span className="font-semibold text-[var(--text-primary)]">Sources</span>
              <div className="flex items-center gap-1.5 text-[11px] font-semibold">
                <span className="px-2.5 py-0.5 rounded-full bg-[var(--card-subtle)]">myScheme</span>
                <span className="px-2.5 py-0.5 rounded-full bg-[var(--card-subtle)]">data.gov.in</span>
                <span className="px-2.5 py-0.5 rounded-full bg-[var(--card-subtle)]">NSP</span>
              </div>
            </div>
          </div>
        </div>

        {/* PRIORITIZED MATCHING SCHEMES */}
        <section className="space-y-6 pt-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div>
              <h2 className="text-3xl font-semibold tracking-[-0.03em] text-[var(--text-primary)]">
                Prioritized Matching Schemes
              </h2>
              <p className="text-sm text-[var(--text-secondary)] mt-1">
                Displaying {Math.min(showAll ? filteredSchemes.length : 12, filteredSchemes.length)} of {filteredSchemes.length} matching schemes
              </p>
            </div>

            <div className="flex items-center gap-2 self-start">
              {[
                { id: 'all', label: 'All Levels' },
                { id: 'central', label: 'Central Sector' },
                { id: 'state', label: `${profile.state} State` },
              ].map((tab) => (
                <button
                  key={tab.id}
                  onClick={() => setActiveTab(tab.id as 'all' | 'central' | 'state')}
                  className={`px-4 py-2 rounded-[24px] text-xs font-semibold transition-colors ${
                    activeTab === tab.id
                      ? 'bg-[#0e0f0c] text-white dark:bg-[#9fe870] dark:text-[#0e0f0c]'
                      : 'bg-[var(--card-bg)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                  }`}
                >
                  {tab.label}
                </button>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {(showAll ? filteredSchemes : filteredSchemes.slice(0, 12)).map(result => (
              <SchemeCard
                key={result.scheme.id}
                result={result}
                userProfile={profile}
                onBookmarkToggle={handleToggleBookmark}
                isBookmarked={savedSchemeIds.includes(result.scheme.id)}
              />
            ))}
          </div>

          {filteredSchemes.length > 12 && (
            <div className="pt-4 text-center">
              <button
                onClick={() => setShowAll(!showAll)}
                className="wise-btn-tertiary px-6 py-3 text-sm"
              >
                {showAll ? 'Show Top 12 Recommended Only' : `View All ${filteredSchemes.length} Relevant Schemes ↓`}
              </button>
            </div>
          )}
        </section>

      </main>
    </div>
  );
}
