'use client';

import React, { useState, useMemo, useEffect } from 'react';
import Link from 'next/link';
import { Navbar } from '@/components/Navbar';
import { Scheme, SchemeCategory, UserProfile } from '@/lib/types';
import { API_BASE_URL } from '@/lib/api';
import {
  Search,
  Clock,
  IndianRupee,
  ChevronRight,
  ArrowUpRight,
  Loader2,
  AlertCircle,
  RefreshCw
} from 'lucide-react';

export default function SearchPage() {
  const [schemes, setSchemes] = useState<Scheme[]>([]);
  const [loading, setLoading] = useState(true);
  const [fetchError, setFetchError] = useState<string | null>(null);
  const [reloadTick, setReloadTick] = useState(0);
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedCategory, setSelectedCategory] = useState<string>('all');
  const [selectedLevel, setSelectedLevel] = useState<string>('all');
  const [profile, setProfile] = useState<UserProfile | null>(null);

  useEffect(() => {
    Promise.resolve().then(() => {
      const stored = localStorage.getItem('soochai_profile');
      if (stored) {
        try {
          setProfile(JSON.parse(stored));
        } catch {}
      }
    });
  }, []);

  useEffect(() => {
    let active = true;
    const controller = new AbortController();

    async function loadSchemes() {
      try {
        const res = await fetch(`${API_BASE_URL}/api/schemes`, { signal: controller.signal });
        if (!res.ok) {
          const errBody = await res.json().catch(() => ({}));
          throw new Error(errBody.error || `Server returned ${res.status}`);
        }
        const data = await res.json();
        if (!active) return;
        setSchemes(Array.isArray(data) ? data : []);
        setFetchError(null);
      } catch (err) {
        if (!active || controller.signal.aborted) return;
        setFetchError(err instanceof Error ? err.message : 'Unable to fetch schemes from backend.');
        setSchemes([]);
      } finally {
        if (active) setLoading(false);
      }
    }

    loadSchemes();
    return () => {
      active = false;
      controller.abort();
    };
  }, [reloadTick]);

  const handleRetryLoad = () => {
    setLoading(true);
    setFetchError(null);
    setReloadTick((t) => t + 1);
  };

  const categories = useMemo(() => {
    return Array.from(new Set(schemes.map(s => s.categoryTag))) as SchemeCategory[];
  }, [schemes]);

  const filtered = useMemo(() => {
    return schemes.filter(scheme => {
      if (searchQuery.trim()) {
        const q = searchQuery.toLowerCase();
        const match =
          scheme.name.toLowerCase().includes(q) ||
          scheme.description.toLowerCase().includes(q) ||
          scheme.ministry.toLowerCase().includes(q) ||
          (scheme.nameHindi && scheme.nameHindi.toLowerCase().includes(q));
        if (!match) return false;
      }

      if (selectedLevel !== 'all' && scheme.level !== selectedLevel) return false;
      if (selectedCategory !== 'all' && scheme.categoryTag !== selectedCategory) return false;

      return true;
    });
  }, [schemes, searchQuery, selectedLevel, selectedCategory]);

  return (
    <div className="min-h-screen bg-[var(--background)] text-[var(--text-primary)] flex flex-col transition-colors duration-200">
      <Navbar currentProfile={profile} />

      <main className="mx-auto w-full max-w-[1200px] px-4 sm:px-6 py-8 sm:py-12 flex-1">

        <div className="mb-8 flex flex-col sm:flex-row sm:items-end justify-between gap-4">
          <div>
            <h1 className="wise-display text-4xl sm:text-5xl text-[var(--text-primary)] uppercase">
              SCHEME DIRECTORY
            </h1>
            <p className="text-base text-[var(--text-secondary)] mt-3">
              Explore active public welfare programs across Indian ministries and state departments.
            </p>
          </div>
          <div className="burple-badge inline-flex items-center gap-2 self-start sm:self-auto px-4 py-2">
            <span className="w-2 h-2 rounded-full bg-[#5865f2]" />
            <span className="text-xs font-semibold">
              {loading ? 'Loading schemes...' : `${filtered.length} of ${schemes.length} Schemes Available`}
            </span>
          </div>
        </div>

        {/* Search & Filter Bar */}
        <div className="mb-8 flex flex-col md:flex-row gap-3">
          <div className="relative flex-1">
            <Search className="absolute left-4 top-1/2 -translate-y-1/2 h-4 w-4 text-[var(--text-muted)]" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Search by scheme name, ministry, or keywords (e.g. loan, farmer, housing)..."
              className="w-full wise-input pl-11 pr-4 py-3 text-base"
            />
          </div>

          <select
            value={selectedLevel}
            onChange={(e) => setSelectedLevel(e.target.value)}
            className="wise-input px-4 py-3 text-sm font-semibold"
          >
            <option value="all">All Government Tiers</option>
            <option value="central">Central Sector</option>
            <option value="state">State Specific</option>
            <option value="centrally_sponsored">Centrally Sponsored</option>
          </select>

          <select
            value={selectedCategory}
            onChange={(e) => setSelectedCategory(e.target.value)}
            className="wise-input px-4 py-3 text-sm font-semibold"
          >
            <option value="all">All Categories</option>
            {categories.map(c => (
              <option key={c} value={c}>{c}</option>
            ))}
          </select>
        </div>

        {fetchError && (
          <div className="mb-8 rounded-[24px] p-5 bg-[var(--negative-surface)] border border-[var(--negative-border)] flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div className="flex items-start gap-3 text-sm text-[var(--negative-text)]">
              <AlertCircle className="h-5 w-5 shrink-0 mt-0.5" />
              <div>
                <p className="font-semibold">Unable to load scheme directory</p>
                <p className="text-xs opacity-90 mt-0.5">{fetchError}</p>
              </div>
            </div>
            <button
              type="button"
              onClick={handleRetryLoad}
              className="wise-btn-secondary px-4 py-2 text-xs inline-flex items-center gap-1.5 shrink-0"
            >
              <RefreshCw className="h-3.5 w-3.5" />
              <span>Retry</span>
            </button>
          </div>
        )}

        {loading ? (
          <div className="py-16 flex flex-col items-center justify-center gap-3">
            <Loader2 className="h-8 w-8 animate-spin text-[var(--accent-burple)]" />
            <p className="text-sm text-[var(--text-secondary)]">Loading government schemes from database...</p>
          </div>
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {filtered.map(scheme => (
              <div
                key={scheme.id}
                className="wise-card p-6 flex flex-col justify-between group"
              >
                <div>
                  <div className="flex items-center justify-between gap-2 mb-4">
                    <div className="flex flex-wrap items-center gap-2">
                      <span className="rounded-full bg-[var(--card-subtle)] px-3 py-1 text-xs font-semibold text-[var(--text-primary)]">
                        {scheme.level === 'central' ? 'Central' : scheme.state}
                      </span>
                      <span className="text-xs font-semibold text-[var(--accent-burple-text)]">
                        {scheme.categoryTag}
                      </span>
                    </div>

                    <Link
                      href={`/scheme/${scheme.id}`}
                      className="flex h-8 w-8 items-center justify-center rounded-full bg-[var(--card-subtle)] hover:bg-[var(--border-subtle)] text-[var(--text-primary)] transition-colors shrink-0"
                      title="View Details"
                    >
                      <ArrowUpRight className="h-4 w-4" />
                    </Link>
                  </div>

                  <div className="mb-3">
                    <Link href={`/scheme/${scheme.id}`} className="block group/title">
                      <h3 className="text-lg font-semibold text-[var(--text-primary)] group-hover/title:text-[var(--accent-burple)] transition-colors leading-snug">
                        {scheme.name}
                      </h3>
                    </Link>
                    <p className="text-xs text-[var(--text-muted)] mt-1 line-clamp-1">
                      {scheme.ministry}
                    </p>
                  </div>

                  <p className="text-sm text-[var(--text-secondary)] mb-4 line-clamp-2 leading-relaxed">
                    {scheme.description}
                  </p>

                  <div className="mb-5 rounded-2xl bg-[var(--card-subtle)] p-3.5 flex items-center justify-between gap-2 text-xs">
                    <div>
                      <span className="text-[11px] font-semibold text-[var(--text-muted)] block">
                        Benefit
                      </span>
                      <div className="font-semibold text-[var(--text-primary)] flex items-center gap-1 mt-0.5 text-sm">
                        <IndianRupee className="h-3.5 w-3.5 text-[var(--accent-burple)] shrink-0" />
                        <span>{scheme.benefitAmount || scheme.benefits[0]}</span>
                      </div>
                    </div>

                    <div className="text-right shrink-0">
                      <span className="wise-badge-positive inline-flex items-center gap-1 px-2.5 py-0.5 text-[11px] font-semibold">
                        <Clock className="h-3 w-3" />
                        <span>{scheme.deadline || 'Ongoing'}</span>
                      </span>
                    </div>
                  </div>
                </div>

                <div className="pt-4 border-t border-[var(--border-subtle)] flex items-center justify-between gap-2">
                  <Link
                    href={`/scheme/${scheme.id}`}
                    className="wise-btn-secondary inline-flex items-center gap-1 px-4 py-2 text-xs"
                  >
                    <span>View Details</span>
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
            ))}
          </div>
        )}

      </main>
    </div>
  );
}
