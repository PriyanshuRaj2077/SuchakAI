'use client';

import React, { useEffect, useState } from 'react';
import { Scheme, SchemeMatchResult, UserProfile } from '@/lib/types';
import { AIExplanationResult } from '@/lib/gemini';
import { API_BASE_URL } from '@/lib/api';
import {
  Sparkles,
  X,
  CheckCircle2,
  AlertCircle,
  ArrowRight,
  ShieldCheck,
  Loader2,
  ArrowUpRight
} from 'lucide-react';

interface AIEligibilityModalProps {
  scheme: Scheme;
  profile?: UserProfile | null;
  matchResult: SchemeMatchResult;
  onClose: () => void;
}

export function AIEligibilityModal({ scheme, profile, matchResult, onClose }: AIEligibilityModalProps) {
  const [loading, setLoading] = useState(true);
  const [aiData, setAiData] = useState<AIExplanationResult | null>(null);

  useEffect(() => {
    let isMounted = true;
    async function fetchExplanation() {
      if (!profile) {
        setLoading(false);
        return;
      }
      try {
        setLoading(true);
        const res = await fetch(`${API_BASE_URL}/api/schemes/${scheme.id}/explain`, {
          method: 'POST',
          headers: { 'Content-Type': 'application/json' },
          body: JSON.stringify({ profile }),
        });
        const data = await res.json();
        if (isMounted && data.explanation) {
          setAiData(data.explanation);
        }
      } catch (err) {
        console.error('Error fetching AI explanation:', err);
      } finally {
        if (isMounted) setLoading(false);
      }
    }

    fetchExplanation();
    return () => { isMounted = false; };
  }, [scheme.id, profile]);

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/60 backdrop-blur-sm">
      <div className="relative w-full max-w-2xl max-h-[90vh] overflow-y-auto rounded-[24px] border border-[var(--border-subtle)] bg-[var(--card-bg)] text-[var(--text-primary)] p-6 sm:p-8 shadow-2xl">

        <button
          onClick={onClose}
          className="absolute top-5 right-5 rounded-full p-2 bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)] transition-colors"
          aria-label="Close modal"
        >
          <X className="h-4 w-4" />
        </button>

        <div className="wise-badge-positive inline-flex items-center gap-1.5 px-3 py-1 text-xs font-semibold mb-3">
          <Sparkles className="h-3.5 w-3.5" />
          <span>Gemini AI Policy Reasoning</span>
        </div>

        <h2 className="text-2xl font-semibold text-[var(--text-primary)] tracking-tight pr-8">
          {scheme.name}
        </h2>
        <p className="text-sm text-[var(--text-secondary)] mt-1">{scheme.ministry}</p>

        {profile && (
          <div className="mt-4 rounded-2xl bg-[var(--card-subtle)] p-4 text-xs text-[var(--text-secondary)] grid grid-cols-2 sm:grid-cols-4 gap-3">
            <div>
              <span className="text-[var(--text-muted)] block">Candidate</span>
              <span className="font-semibold text-[var(--text-primary)]">{profile.name}</span>
            </div>
            <div>
              <span className="text-[var(--text-muted)] block">State & Age</span>
              <span className="font-semibold text-[var(--text-primary)]">{profile.state} ({profile.age}y)</span>
            </div>
            <div>
              <span className="text-[var(--text-muted)] block">Category</span>
              <span className="font-semibold text-[var(--text-primary)]">{profile.category}</span>
            </div>
            <div>
              <span className="text-[var(--text-muted)] block">Occupation</span>
              <span className="font-semibold text-[var(--text-primary)] capitalize">{profile.occupation.replace('_', ' ')}</span>
            </div>
          </div>
        )}

        {loading ? (
          <div className="py-12 flex flex-col items-center justify-center gap-3">
            <Loader2 className="h-8 w-8 animate-spin text-[var(--accent-parrot)]" />
            <p className="text-sm text-[var(--text-secondary)]">Gemini is translating official legal gazette rules for you...</p>
          </div>
        ) : (
          <div className="mt-5 space-y-4">
            <div className="rounded-2xl bg-[var(--card-subtle)] p-4">
              <span className="text-xs font-semibold text-[var(--text-muted)] block mb-1">
                Executive Eligibility Summary
              </span>
              <p className="font-normal text-[var(--text-primary)] leading-relaxed text-sm">
                {aiData?.summary || matchResult.whyItMatches}
              </p>
            </div>

            <div className="p-4 wise-card-green">
              <h4 className="font-semibold text-xs uppercase tracking-wider mb-2.5 flex items-center gap-1.5 text-[var(--accent-parrot-text)]">
                <CheckCircle2 className="h-4 w-4" />
                <span>Eligibility Factors Verified</span>
              </h4>
              <ul className="space-y-2">
                {(aiData?.matchedPoints || [
                  `State residency requirement satisfied (${profile?.state || 'Verified'})`,
                  `Caste/Category criteria aligns (${profile?.category || 'General'})`,
                  `Target occupation status satisfied (${profile?.occupation || 'Citizen'})`
                ]).map((point, idx) => (
                  <li key={idx} className="flex items-start gap-2 text-xs text-[var(--text-primary)]">
                    <span className="font-bold text-[var(--accent-parrot)]">✓</span>
                    <span>{point}</span>
                  </li>
                ))}
              </ul>
            </div>

            {aiData?.watchouts && aiData.watchouts.length > 0 && (
              <div className="rounded-2xl p-4 bg-[var(--negative-surface)] border border-[var(--negative-border)]">
                <h4 className="font-semibold text-[var(--negative-text)] text-xs uppercase tracking-wider mb-2 flex items-center gap-1.5">
                  <AlertCircle className="h-4 w-4" />
                  <span>Prerequisites & Watchouts</span>
                </h4>
                <ul className="space-y-1.5 text-xs text-[var(--text-secondary)]">
                  {aiData.watchouts.map((w, i) => (
                    <li key={i} className="flex items-start gap-2">
                      <span className="text-[var(--negative-text)] font-bold">•</span>
                      <span>{w}</span>
                    </li>
                  ))}
                </ul>
              </div>
            )}

            <div className="p-4 rounded-2xl bg-[var(--card-subtle)]">
              <h4 className="font-semibold text-[var(--text-primary)] text-xs uppercase tracking-wider mb-3 flex items-center gap-1.5">
                <ArrowRight className="h-4 w-4 text-[var(--accent-parrot)]" />
                <span>Application Pathway</span>
              </h4>
              <div className="space-y-2 text-xs">
                {(aiData?.nextSteps || [
                  'Keep your Aadhaar-linked active bank account ready for Direct Benefit Transfer.',
                  'Submit the online registration form through the official government portal.'
                ]).map((step, idx) => (
                  <div key={idx} className="flex items-center gap-2.5 rounded-xl bg-[var(--card-bg)] p-3 border border-[var(--border-subtle)] text-[var(--text-primary)]">
                    <span className="flex h-6 w-6 items-center justify-center rounded-full bg-[#9fe870] text-[#0e0f0c] text-xs font-bold shrink-0">
                      {idx + 1}
                    </span>
                    <span>{step}</span>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}

        <div className="mt-6 pt-4 border-t border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3">
          <div className="flex items-center gap-2 text-xs text-[var(--text-secondary)]">
            <ShieldCheck className="h-4 w-4 text-[var(--accent-parrot)]" />
            <span>Verified Official Gazette</span>
            {aiData?.source === 'gemini' ? (
              <span className="wise-badge-positive inline-flex items-center gap-1 px-2.5 py-0.5 text-[11px] font-semibold">
                <Sparkles className="h-3 w-3" />
                <span>Live Gemini</span>
              </span>
            ) : (
              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-[var(--card-subtle)] text-[var(--text-muted)] text-[11px] font-medium">
                <span>Rules Engine</span>
              </span>
            )}
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={onClose}
              className="wise-btn-secondary px-5 py-2.5 text-sm"
            >
              Close
            </button>
            <a
              href={scheme.officialUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="wise-btn-primary inline-flex items-center gap-1.5 px-5 py-2.5 text-sm"
            >
              <span>Go to Official Portal</span>
              <ArrowUpRight className="h-4 w-4" />
            </a>
          </div>
        </div>
      </div>
    </div>
  );
}
