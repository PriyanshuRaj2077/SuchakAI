'use client';

import React, { use, useState, useEffect } from 'react';
import Link from 'next/link';
import { Navbar } from '@/components/Navbar';
import { SEED_SCHEMES } from '@/lib/data/seed-schemes';
import { evaluateSchemeEligibility } from '@/lib/matching';
import { UserProfile } from '@/lib/types';
import { AIExplanationResult } from '@/lib/gemini';
import { API_BASE_URL } from '@/lib/api';
import {
  Building2,
  Sparkles,
  ExternalLink,
  ArrowLeft,
  CheckCircle2,
  AlertTriangle,
  FileText,
  Clock,
  IndianRupee,
  ShieldCheck,
  ChevronRight,
  Info
} from 'lucide-react';

const DEFAULT_CITIZEN_PROFILE: UserProfile = {
  name: 'Citizen',
  age: 25,
  gender: 'all',
  state: 'All India',
  category: 'General',
  occupation: 'job_seeker',
  education: 'undergraduate',
  annualIncome: 250000,
  isRural: false,
  hasDisability: false,
  interests: ['Higher Education Scholarships', 'Skill Training & Employment']
};

export default function SchemeDetailPage({ params }: { params: Promise<{ id: string }> }) {
  const resolvedParams = use(params);
  const schemeId = resolvedParams.id;

  const [profile, setProfile] = useState<UserProfile>(DEFAULT_CITIZEN_PROFILE);
  const [aiExplanation, setAiExplanation] = useState<AIExplanationResult | null>(null);
  const [loadingAI, setLoadingAI] = useState(true);

  const scheme = SEED_SCHEMES.find(s => s.id === schemeId || s.slug === schemeId) || SEED_SCHEMES[0];

  useEffect(() => {
    Promise.resolve().then(() => {
      const stored = localStorage.getItem('soochai_profile');
      if (stored) {
        try {
          setProfile(JSON.parse(stored));
        } catch { }
      }
    });
  }, []);

  const matchResult = evaluateSchemeEligibility(scheme, profile);

  useEffect(() => {
    let isMounted = true;
    async function fetchAI() {
      try {
        setLoadingAI(true);
        const res = await fetch(`${API_BASE_URL}/api/schemes/${scheme.id}/explain`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ profile })
        });
        const data = await res.json();
        if (isMounted && data.explanation) {
          setAiExplanation(data.explanation);
        }
      } catch (err) {
        console.error('Error fetching AI explanation:', err);
      } finally {
        if (isMounted) setLoadingAI(false);
      }
    }
    fetchAI();
    return () => { isMounted = false; };
  }, [scheme.id, profile]);

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--text-primary)] flex flex-col transition-colors duration-200">
      <Navbar currentProfile={profile} />

      <main className="mx-auto w-full max-w-[1040px] px-4 sm:px-6 py-8 flex-1 space-y-6">

        {/* Back Link & Badges */}
        <div className="flex flex-wrap items-center justify-between gap-3">
          <Link
            href="/dashboard"
            className="inline-flex items-center gap-1.5 text-sm font-semibold text-[var(--text-secondary)] hover:text-[var(--text-primary)] transition-colors"
          >
            <ArrowLeft className="h-4 w-4" />
            <span>Back to Dashboard</span>
          </Link>

          <div className="flex items-center gap-2">
            <span className="rounded-full bg-[var(--card-bg)] px-3.5 py-1 text-xs font-semibold text-[var(--text-primary)]">
              {scheme.categoryTag}
            </span>
            <span className="rounded-full bg-[var(--card-bg)] px-3.5 py-1 text-xs font-semibold text-[var(--text-secondary)]">
              {scheme.level === 'central' ? 'Central Sector' : `${scheme.state} State`}
            </span>
          </div>
        </div>

        {/* Scheme Header Banner */}
        <section className="wise-card p-6 sm:p-8">
          <div className="flex flex-col md:flex-row md:items-start justify-between gap-6">
            <div className="space-y-3">
              <span className="text-xs font-semibold text-[var(--text-secondary)] uppercase tracking-wider flex items-center gap-1.5">
                <Building2 className="h-4 w-4 text-[var(--accent-parrot)]" />
                {scheme.ministry}
              </span>

              <h1 className="text-3xl sm:text-4xl font-black text-[var(--text-primary)] tracking-tight leading-tight">
                {scheme.name}
              </h1>

              {scheme.nameHindi && (
                <p className="text-sm font-medium text-[var(--text-muted)]">{scheme.nameHindi}</p>
              )}

              <p className="text-base text-[var(--text-secondary)] max-w-2xl leading-relaxed pt-1">
                {scheme.description}
              </p>
            </div>

            {/* Dark Feature Match Card */}
            <div className="wise-card-dark p-6 text-center shrink-0 min-w-[230px]">
              <span className="text-xs font-semibold text-[#e8ebe6]/75 block mb-1">Personal Match</span>
              <div className="text-5xl font-black text-[#9fe870]">
                {matchResult.matchScore}%
              </div>
              <div className="mt-2 text-xs font-semibold text-[#9fe870] flex items-center justify-center gap-1">
                <CheckCircle2 className="h-3.5 w-3.5" />
                <span>{matchResult.isEligible ? 'Highly Eligible' : 'Conditionally Eligible'}</span>
              </div>
              <a
                href={scheme.officialUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="mt-5 wise-btn-primary flex items-center justify-center gap-1.5 w-full py-3 px-4 text-sm"
              >
                <span>Apply on Official Portal</span>
                <ExternalLink className="h-4 w-4" />
              </a>
            </div>
          </div>
        </section>

        <div className="space-y-6">
          {/* 1. Target Beneficiaries */}
          <div className="wise-card p-6">
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-2 flex items-center gap-2">
              <Info className="h-4 w-4 text-[var(--accent-parrot)]" />
              <span>1. Target Beneficiaries (Who It Is For)</span>
            </h3>
            <p className="text-sm text-[var(--text-secondary)] leading-relaxed">
              {scheme.whoIsItFor}
            </p>
          </div>

          {/* 2. Gemini AI Reasoning */}
          <div className="wise-card p-6">
            <div className="wise-badge-positive inline-flex items-center gap-1.5 px-3 py-1 text-xs font-semibold mb-3">
              <Sparkles className="h-3.5 w-3.5" />
              <span>2. Why It Matches Your Profile ({loadingAI ? 'Analyzing...' : 'Gemini Reasoning'})</span>
            </div>

            <p className="text-base font-medium text-[var(--text-primary)] mb-4 leading-relaxed">
              {aiExplanation?.summary || matchResult.whyItMatches}
            </p>

            <div className="grid grid-cols-1 md:grid-cols-2 gap-4 pt-2">
              <div className="p-4 wise-card-green">
                <h4 className="text-xs font-semibold text-[var(--accent-parrot-text)] uppercase tracking-wider mb-2.5 flex items-center gap-1.5">
                  <CheckCircle2 className="h-4 w-4" />
                  <span>Criteria Met</span>
                </h4>
                <ul className="space-y-2 text-xs text-[var(--text-primary)]">
                  {(aiExplanation?.matchedPoints || [
                    `State: Resident of ${profile.state}`,
                    `Category: Fits within ${profile.category} guidelines`,
                    `Occupation: Aligns with ${profile.occupation.replace('_', ' ')} status`
                  ]).map((point, idx) => (
                    <li key={idx} className="flex items-start gap-2">
                      <span className="text-[var(--accent-parrot)] font-bold">✓</span>
                      <span>{point}</span>
                    </li>
                  ))}
                </ul>
              </div>

              {aiExplanation?.watchouts && aiExplanation.watchouts.length > 0 && (
                <div className="p-4 rounded-2xl bg-[var(--negative-surface)] border border-[var(--negative-border)]">
                  <h4 className="text-xs font-semibold text-[var(--negative-text)] uppercase tracking-wider mb-2.5 flex items-center gap-1.5">
                    <AlertTriangle className="h-4 w-4" />
                    <span>Watchouts & Verification</span>
                  </h4>
                  <ul className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                    {aiExplanation.watchouts.map((w, idx) => (
                      <li key={idx} className="flex items-start gap-2">
                        <span className="text-[var(--negative-text)] font-bold">•</span>
                        <span>{w}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          </div>

          {/* 3. Eligibility Criteria */}
          <div className="wise-card p-6">
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-3">
              3. Official Eligibility Criteria
            </h3>
            <p className="text-xs text-[var(--text-secondary)] leading-relaxed bg-[var(--card-subtle)] p-4 rounded-2xl mb-4 font-mono">
              {scheme.eligibility.rawText}
            </p>

            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 text-xs">
              <div className="p-3.5 rounded-2xl bg-[var(--card-subtle)]">
                <span className="text-[var(--text-muted)] block">Age Range</span>
                <span className="font-semibold text-[var(--text-primary)] text-sm">
                  {scheme.eligibility.ageMin || 0} - {scheme.eligibility.ageMax || 'No Limit'} yrs
                </span>
              </div>
              <div className="p-3.5 rounded-2xl bg-[var(--card-subtle)]">
                <span className="text-[var(--text-muted)] block">Income Ceiling</span>
                <span className="font-semibold text-[var(--text-primary)] text-sm">
                  {scheme.eligibility.incomeMax ? `₹${(scheme.eligibility.incomeMax / 100000).toFixed(1)} Lakh/yr` : 'No Income Cap'}
                </span>
              </div>
              <div className="p-3.5 rounded-2xl bg-[var(--card-subtle)]">
                <span className="text-[var(--text-muted)] block">Target Category</span>
                <span className="font-semibold text-[var(--text-primary)] text-sm">
                  {scheme.eligibility.categories.join(', ')}
                </span>
              </div>
              <div className="p-3.5 rounded-2xl bg-[var(--card-subtle)]">
                <span className="text-[var(--text-muted)] block">Gender</span>
                <span className="font-semibold text-[var(--text-primary)] capitalize text-sm">
                  {scheme.eligibility.gender || 'All Genders'}
                </span>
              </div>
            </div>
          </div>

          {/* 4. Benefits */}
          <div className="wise-card p-6">
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-2 flex items-center gap-2">
              <IndianRupee className="h-4 w-4 text-[var(--accent-parrot)]" />
              <span>4. Scheme Benefits</span>
            </h3>
            <div className="text-xl font-black text-[var(--accent-parrot-text)] mb-3">
              {scheme.benefitAmount || 'Direct Welfare Benefits'}
            </div>
            <ul className="space-y-2">
              {scheme.benefits.map((b, i) => (
                <li key={i} className="flex items-start gap-2.5 text-sm text-[var(--text-secondary)]">
                  <span className="h-2 w-2 rounded-full bg-[#9fe870] mt-2 shrink-0" />
                  <span>{b}</span>
                </li>
              ))}
            </ul>
          </div>

          {/* 5. Mandatory Documents */}
          <div className="wise-card p-6">
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-3 flex items-center gap-2">
              <FileText className="h-4 w-4 text-[var(--accent-parrot)]" />
              <span>5. Mandatory Documents Checklist</span>
            </h3>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {scheme.requiredDocuments.map((doc, i) => (
                <div key={i} className="flex items-center gap-2.5 p-3.5 rounded-2xl bg-[var(--card-subtle)] text-sm text-[var(--text-primary)]">
                  <CheckCircle2 className="h-4 w-4 text-[var(--accent-parrot)] shrink-0" />
                  <span>{doc}</span>
                </div>
              ))}
            </div>
          </div>

          {/* 6. Application Procedure */}
          <div className="wise-card p-6">
            <h3 className="text-lg font-semibold text-[var(--text-primary)] mb-4 flex items-center gap-2">
              <ChevronRight className="h-4 w-4 text-[var(--accent-parrot)]" />
              <span>6. Application Procedure ({scheme.applicationMode.toUpperCase()})</span>
            </h3>
            <div className="space-y-3">
              {scheme.applicationProcedure.map((step, idx) => (
                <div key={idx} className="flex items-start gap-3 p-3.5 rounded-2xl bg-[var(--card-subtle)] text-sm">
                  <span className="flex h-6 w-6 items-center justify-center rounded-full bg-[#9fe870] text-[#0e0f0c] font-bold shrink-0 text-xs">
                    {idx + 1}
                  </span>
                  <span className="pt-0.5 leading-relaxed text-[var(--text-primary)]">{step}</span>
                </div>
              ))}
            </div>
          </div>

          {/* 7. Official Portal */}
          <div className="wise-card p-6 flex flex-col sm:flex-row items-center justify-between gap-4">
            <div>
              <h3 className="text-lg font-semibold text-[var(--text-primary)]">
                7. Official Verification & Portal Link
              </h3>
              <p className="text-sm text-[var(--text-secondary)] mt-0.5">
                Host Portal: <strong className="text-[var(--text-primary)]">{scheme.portalName}</strong>
              </p>
            </div>
            <a
              href={scheme.officialUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="wise-btn-primary inline-flex items-center gap-2 px-6 py-3 text-sm shrink-0"
            >
              <span>Open {scheme.portalName}</span>
              <ExternalLink className="h-4 w-4" />
            </a>
          </div>

          {/* 8. Deadline & Verification */}
          <div className="wise-card p-6 grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div>
              <span className="text-xs font-semibold text-[var(--text-muted)] block mb-1">8. Application Deadline / Status</span>
              <div className="text-sm font-semibold text-[var(--text-primary)] flex items-center gap-2">
                <Clock className="h-4 w-4 text-[var(--caution-icon)]" />
                <span>{scheme.deadline || 'Ongoing Open Scheme'}</span>
              </div>
            </div>
            <div>
              <span className="text-xs font-semibold text-[var(--text-muted)] block mb-1">Data Verification Stamp</span>
              <div className="text-sm font-semibold text-[var(--accent-parrot-text)] flex items-center gap-2">
                <ShieldCheck className="h-4 w-4 text-[var(--accent-parrot)]" />
                <span>Verified against official gazette on {scheme.lastVerifiedDate}</span>
              </div>
            </div>
          </div>

          {/* 9. Inconsistencies */}
          {scheme.inconsistencies && scheme.inconsistencies.length > 0 && (
            <div className="rounded-[24px] p-6 bg-[var(--negative-surface)] border border-[var(--negative-border)]">
              <h3 className="text-sm font-semibold text-[var(--negative-text)] mb-2 flex items-center gap-2">
                <AlertTriangle className="h-4 w-4" />
                <span>9. Cross-Source Inconsistencies Detected</span>
              </h3>
              <ul className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                {scheme.inconsistencies.map((item, idx) => (
                  <li key={idx} className="flex items-start gap-2">
                    <span className="text-[var(--negative-text)]">•</span>
                    <span>{item}</span>
                  </li>
                ))}
              </ul>
            </div>
          )}
        </div>
      </main>
    </div>
  );
}
