'use client';

import React, { useState } from 'react';
import Link from 'next/link';
import { SchemeMatchResult, UserProfile } from '@/lib/types';
import {
  Target,
  ListChecks,
  Clock,
  IndianRupee,
  CheckCircle2,
  AlertTriangle,
  ChevronRight,
  Building2,
  ArrowUpRight,
  Bookmark
} from 'lucide-react';
import { AIEligibilityModal } from './AIEligibilityModal';

interface SchemeCardProps {
  result: SchemeMatchResult;
  userProfile?: UserProfile | null;
  onBookmarkToggle?: (schemeId: string) => void;
  isBookmarked?: boolean;
}

export function SchemeCard({ result, userProfile, onBookmarkToggle, isBookmarked }: SchemeCardProps) {
  const { scheme, matchScore, isEligible, whyItMatches, cautionNotes } = result;
  const [showAIModal, setShowAIModal] = useState(false);

  return (
    <>
      <div className="wise-card p-6 flex flex-col justify-between group">
        <div>
          {/* Top Row: Scope pills & Match Score */}
          <div className="flex items-center justify-between gap-2.5 mb-4">
            <div className="flex flex-wrap items-center gap-2">
              <span className="inline-flex items-center gap-1.5 rounded-full bg-[var(--card-subtle)] px-3 py-1 text-xs font-semibold text-[var(--text-primary)]">
                <Building2 className="h-3.5 w-3.5 text-[var(--accent-burple)]" />
                <span>{scheme.level === 'central' ? 'Central' : scheme.state}</span>
              </span>
              <span className="rounded-full bg-[var(--card-subtle)] px-3 py-1 text-xs font-medium text-[var(--text-secondary)]">
                {scheme.categoryTag}
              </span>
            </div>

            <div className="flex items-center gap-1.5">
              <span className={isEligible
                ? 'burple-badge px-3 py-1 text-xs font-semibold inline-flex items-center gap-1.5'
                : 'rounded-full bg-[var(--card-subtle)] px-3 py-1 text-xs font-semibold text-[var(--text-secondary)] inline-flex items-center gap-1.5'
              }>
                <Target className="h-3.5 w-3.5 shrink-0" />
                <span>{matchScore}% Match</span>
              </span>

              {onBookmarkToggle && (
                <button
                  type="button"
                  onClick={() => onBookmarkToggle(scheme.id)}
                  className={`flex h-8 w-8 items-center justify-center rounded-full transition-colors shrink-0 ${
                    isBookmarked
                      ? 'bg-[#5865f2] text-white'
                      : 'bg-[var(--card-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                  }`}
                  title={isBookmarked ? 'Remove bookmark' : 'Save scheme'}
                  aria-label={isBookmarked ? 'Remove bookmark' : 'Save scheme'}
                >
                  <Bookmark className={`h-3.5 w-3.5 ${isBookmarked ? 'fill-current' : ''}`} />
                </button>
              )}

              <Link
                href={`/scheme/${scheme.id}`}
                className="flex h-8 w-8 items-center justify-center rounded-full bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)] transition-colors shrink-0"
                title="View Scheme Details"
              >
                <ArrowUpRight className="h-4 w-4" />
              </Link>
            </div>
          </div>

          {/* Scheme Title & Ministry */}
          <div className="mb-4">
            <Link href={`/scheme/${scheme.id}`} className="block group/title">
              <h3 className="text-xl font-semibold text-[var(--text-primary)] tracking-[-0.02em] leading-snug group-hover/title:text-[var(--accent-burple)] transition-colors">
                {scheme.name}
              </h3>
            </Link>
            <p className="text-xs text-[var(--text-muted)] font-normal mt-1">
              {scheme.nameHindi ? `${scheme.nameHindi} · ` : ''}{scheme.ministry}
            </p>
          </div>

          {/* Financial Benefit Capsule */}
          <div className="mb-4 rounded-2xl bg-[var(--card-subtle)] p-4 flex items-center justify-between gap-3">
            <div>
              <span className="text-xs font-semibold text-[var(--text-muted)] block">
                Direct Benefit Allocation
              </span>
              <div className="text-base font-semibold text-[var(--text-primary)] flex items-center gap-1.5 mt-0.5">
                <IndianRupee className="h-4 w-4 text-[var(--accent-burple)] shrink-0" />
                <span>{scheme.benefitAmount || scheme.benefits[0]}</span>
              </div>
            </div>

            <div className="text-right shrink-0">
              <span className="wise-badge-positive inline-flex items-center gap-1 px-2.5 py-1 text-xs font-semibold">
                <Clock className="h-3 w-3" />
                <span>{scheme.deadline || 'Ongoing'}</span>
              </span>
              <span className="text-[11px] text-[var(--text-muted)] block mt-1">
                Verified: {scheme.lastVerifiedDate}
              </span>
            </div>
          </div>

          {/* Eligibility Summary Box */}
          <div className="mb-5 rounded-2xl bg-[var(--card-subtle)] p-4">
            <div className="flex items-start gap-2.5 text-sm">
              <div className="flex h-5 w-5 items-center justify-center rounded-full bg-[var(--accent-parrot-badge-bg)] text-[var(--accent-parrot-text)] shrink-0 mt-0.5">
                <CheckCircle2 className="h-3.5 w-3.5" />
              </div>
              <div className="flex-1 min-w-0">
                <span className="font-semibold text-[var(--text-primary)] block mb-0.5 text-xs">Why it matches your profile</span>
                <span className="text-[var(--text-secondary)] text-xs leading-relaxed">{whyItMatches}</span>
              </div>
            </div>

            {cautionNotes && cautionNotes.length > 0 && (
              <div className="mt-3 flex items-start gap-2 text-xs rounded-xl p-2.5 bg-[var(--caution-bg)] border border-[var(--caution-border)]">
                <AlertTriangle className="h-3.5 w-3.5 text-[var(--caution-icon)] shrink-0 mt-0.5" />
                <span className="leading-snug text-[var(--caution-text)]">
                  <strong className="font-semibold text-[var(--caution-label)]">Note: </strong>
                  {cautionNotes[0]}
                </span>
              </div>
            )}
          </div>
        </div>

        {/* Footer Actions */}
        <div className="pt-4 border-t border-[var(--border-subtle)] flex flex-wrap items-center justify-between gap-3">
          <button
            onClick={() => setShowAIModal(true)}
            className="inline-flex items-center gap-1.5 text-xs font-semibold text-[var(--accent-burple-text)] hover:underline py-1"
          >
            <ListChecks className="h-3.5 w-3.5 text-[var(--accent-burple)] shrink-0" />
            <span>Eligibility Breakdown</span>
          </button>

          <div className="flex items-center gap-2">
            <Link
              href={`/scheme/${scheme.id}`}
              className="wise-btn-tertiary inline-flex items-center gap-1 px-4 py-2 text-xs"
            >
              <span>Details</span>
              <ChevronRight className="h-3.5 w-3.5" />
            </Link>

            <a
              href={scheme.officialUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="wise-btn-primary inline-flex items-center gap-1 px-4 py-2 text-xs"
            >
              <span>Apply</span>
              <ArrowUpRight className="h-3.5 w-3.5" />
            </a>
          </div>
        </div>
      </div>

      {showAIModal && (
        <AIEligibilityModal
          scheme={scheme}
          profile={userProfile}
          matchResult={result}
          onClose={() => setShowAIModal(false)}
        />
      )}
    </>
  );
}
