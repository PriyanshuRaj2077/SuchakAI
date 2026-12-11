'use client';

import React from 'react';
import { SchemeCategory } from '@/lib/types';
import { Filter, RotateCcw, Building2, Layers, Check } from 'lucide-react';

interface FilterSidebarProps {
  selectedCategory: string;
  onSelectCategory: (cat: string) => void;
  selectedLevel: string;
  onSelectLevel: (level: string) => void;
  onlyEligible: boolean;
  onToggleOnlyEligible: (val: boolean) => void;
  onResetFilters: () => void;
  categories: SchemeCategory[];
}

export function FilterSidebar({
  selectedCategory,
  onSelectCategory,
  selectedLevel,
  onSelectLevel,
  onlyEligible,
  onToggleOnlyEligible,
  onResetFilters,
  categories
}: FilterSidebarProps) {
  return (
    <aside className="w-full lg:w-64 shrink-0 space-y-6">
      <div className="wise-card p-6">

        <div className="flex items-center justify-between pb-4 mb-4 border-b border-[var(--border-subtle)]">
          <div className="flex items-center gap-2 font-semibold text-sm text-[var(--text-primary)]">
            <Filter className="h-4 w-4 text-[var(--accent-parrot)]" />
            <span>Filter Schemes</span>
          </div>
          <button
            onClick={onResetFilters}
            className="flex items-center gap-1 text-xs font-semibold text-[var(--text-muted)] hover:text-[var(--text-primary)] transition-colors"
          >
            <RotateCcw className="h-3 w-3" />
            <span>Reset</span>
          </button>
        </div>

        <div className="mb-6 p-3.5 rounded-2xl bg-[var(--card-subtle)] flex items-center justify-between">
          <div>
            <span className="text-xs font-semibold text-[var(--text-primary)] block">Strict Eligibility</span>
            <span className="text-[11px] text-[var(--text-muted)] block">Hide incompatible</span>
          </div>
          <button
            onClick={() => onToggleOnlyEligible(!onlyEligible)}
            className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 ease-in-out focus:outline-none ${onlyEligible ? 'bg-[#9fe870]' : 'bg-[var(--border-subtle)]'
              }`}
          >
            <span
              className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-[#0e0f0c] shadow-sm transition duration-200 ease-in-out ${onlyEligible ? 'translate-x-5' : 'translate-x-0'
                }`}
            />
          </button>
        </div>

        <div className="mb-6 space-y-2">
          <label className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)] flex items-center gap-1.5">
            <Building2 className="h-3.5 w-3.5" />
            <span>Government Level</span>
          </label>
          <div className="grid grid-cols-3 gap-1.5 text-xs">
            {['all', 'central', 'state'].map((lvl) => (
              <button
                key={lvl}
                onClick={() => onSelectLevel(lvl)}
                className={`py-2 px-2 rounded-xl font-semibold capitalize transition-colors ${selectedLevel === lvl
                  ? 'bg-[#9fe870] text-[#0e0f0c]'
                  : 'bg-[var(--card-subtle)] text-[var(--text-secondary)] hover:text-[var(--text-primary)]'
                  }`}
              >
                {lvl}
              </button>
            ))}
          </div>
        </div>

        <div className="space-y-2">
          <label className="text-xs font-semibold uppercase tracking-wider text-[var(--text-secondary)] flex items-center gap-1.5">
            <Layers className="h-3.5 w-3.5" />
            <span>Sectors & Themes</span>
          </label>
          <div className="space-y-1">
            <button
              onClick={() => onSelectCategory('all')}
              className={`w-full text-left px-3 py-2 rounded-xl text-xs font-semibold transition-colors flex items-center justify-between ${selectedCategory === 'all'
                ? 'bg-[#e2f6d5] text-[#163300] dark:bg-[#9fe870]/15 dark:text-[#9fe870]'
                : 'text-[var(--text-secondary)] hover:bg-[var(--card-subtle)] hover:text-[var(--text-primary)]'
                }`}
            >
              <span>All Sectors</span>
              {selectedCategory === 'all' && <Check className="h-3.5 w-3.5" />}
            </button>
            {categories.map((cat) => (
              <button
                key={cat}
                onClick={() => onSelectCategory(cat)}
                className={`w-full text-left px-3 py-2 rounded-xl text-xs font-semibold transition-colors flex items-center justify-between ${selectedCategory === cat
                  ? 'bg-[#e2f6d5] text-[#163300] dark:bg-[#9fe870]/15 dark:text-[#9fe870]'
                  : 'text-[var(--text-secondary)] hover:bg-[var(--card-subtle)] hover:text-[var(--text-primary)]'
                  }`}
              >
                <span className="truncate">{cat}</span>
                {selectedCategory === cat && <Check className="h-3.5 w-3.5" />}
              </button>
            ))}
          </div>
        </div>
      </div>
    </aside>
  );
}
