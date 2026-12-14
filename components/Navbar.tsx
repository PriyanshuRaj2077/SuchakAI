'use client';

import React, { useState, useEffect } from 'react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';
import { Search, Bell, Sun, Moon, Menu, X } from 'lucide-react';
import { UserProfile } from '@/lib/types';

interface NavbarProps {
  currentProfile?: UserProfile | null;
}

export function Navbar({ currentProfile }: NavbarProps) {
  const pathname = usePathname();
  const [theme, setTheme] = useState<'dark' | 'light'>('light');
  const [mobileMenuPath, setMobileMenuPath] = useState<string | null>(null);
  const mobileMenuOpen = mobileMenuPath === pathname;

  useEffect(() => {
    Promise.resolve().then(() => {
      const saved = localStorage.getItem('suchakai_theme') as 'dark' | 'light' | null;
      const initialTheme = saved === 'dark' ? 'dark' : 'light';
      setTheme(initialTheme);
      if (initialTheme === 'dark') {
        document.documentElement.classList.add('dark');
        document.documentElement.classList.remove('light');
      } else {
        document.documentElement.classList.add('light');
        document.documentElement.classList.remove('dark');
      }
    });
  }, []);

  const toggleTheme = () => {
    const nextTheme = theme === 'light' ? 'dark' : 'light';
    setTheme(nextTheme);
    localStorage.setItem('suchakai_theme', nextTheme);
    if (nextTheme === 'dark') {
      document.documentElement.classList.add('dark');
      document.documentElement.classList.remove('light');
    } else {
      document.documentElement.classList.add('light');
      document.documentElement.classList.remove('dark');
    }
  };

  const [notificationsOpen, setNotificationsOpen] = useState(false);
  const [notifications, setNotifications] = useState([
    {
      id: '1',
      title: 'PM-KISAN 17th Installment',
      desc: '₹2,000 Direct Benefit Transfer credited to linked Aadhaar bank account.',
      time: '15m ago',
      color: '#5865f2',
      unread: true,
      link: '/scheme/pm-kisan-01'
    },
    {
      id: '2',
      title: 'PM Surya Ghar Muft Bijli Yojana',
      desc: 'New rooftop solar subsidy up to ₹78,000 launched. Check eligibility now.',
      time: '2h ago',
      color: '#16a34a',
      unread: true,
      link: '/scheme/pm-surya-ghar-muft-bijli-yojana'
    },
    {
      id: '3',
      title: 'Ayushman Bharat PM-JAY',
      desc: 'Annual cashless healthcare cover of ₹5,00,000 is active at empaneled hospitals.',
      time: '1d ago',
      color: '#8b5cf6',
      unread: true,
      link: '/scheme/ayushman-bharat-pmjay-05'
    },
    {
      id: '4',
      title: 'National Scholarship Portal 2026-27',
      desc: 'Fresh and renewal applications are now open across central ministries.',
      time: '2d ago',
      color: '#5865f2',
      unread: false,
      link: '/search'
    },
    {
      id: '5',
      title: 'Aadhaar eKYC Verification',
      desc: 'Verify that your Aadhaar is linked to your bank account for zero-interruption DBT.',
      time: '3d ago',
      color: '#7c809b',
      unread: false,
      link: '/onboarding'
    }
  ]);

  const unreadCount = notifications.filter(n => n.unread).length;

  const markAllAsRead = () => {
    setNotifications(prev => prev.map(n => ({ ...n, unread: false })));
  };

  const markAsRead = (id: string) => {
    setNotifications(prev => prev.map(n => n.id === id ? { ...n, unread: false } : n));
  };

  useEffect(() => {
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setNotificationsOpen(false);
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, []);

  const navItems = [
    { label: 'Dashboard', href: '/dashboard' },
    { label: 'Opportunities', href: '/search' },
    { label: 'Citizen Profile', href: '/onboarding' },
  ];

  return (
    <header className="sticky top-0 z-50 w-full bg-[var(--panel-bg)]/95 backdrop-blur-md border-b border-[var(--border-subtle)] transition-colors duration-200">
      <div className="mx-auto max-w-[1200px] px-4 sm:px-6 py-3 flex items-center justify-between gap-4">

        {/* Brand Logo */}
        <Link href="/dashboard" className="flex items-center gap-2.5 group">
          <div className="flex h-9 w-9 items-center justify-center rounded-full bg-[#5865f2] text-white font-black text-base shadow-sm transition-transform group-hover:scale-105">
            S
          </div>
          <span className="text-xl font-black tracking-tight text-[var(--text-primary)]">
            Suchak<span className="text-[var(--accent-burple)]">AI</span>
          </span>
        </Link>

        {/* Center Nav Links */}
        <nav className="hidden md:flex items-center gap-1.5">
          {navItems.map((item) => {
            const isActive = pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`px-4 py-2 rounded-[24px] text-sm font-semibold transition-colors ${
                  isActive
                    ? 'bg-[var(--accent-burple-badge-bg)] text-[var(--accent-burple-text)]'
                    : 'text-[var(--text-secondary)] hover:text-[var(--text-primary)] hover:bg-[var(--card-subtle)]'
                }`}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>

        {/* Right Actions */}
        <div className="flex items-center gap-2 relative">
          <button
            onClick={toggleTheme}
            className="flex h-10 w-10 items-center justify-center rounded-full bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)] transition-colors"
            title={theme === 'dark' ? 'Switch to Light Mode' : 'Switch to Dark Mode'}
            aria-label="Toggle theme"
          >
            {theme === 'dark' ? (
              <Sun className="h-4 w-4 text-[#8b95ff]" />
            ) : (
              <Moon className="h-4 w-4 text-[#5865f2]" />
            )}
          </button>

          <Link
            href="/search"
            className="flex h-10 w-10 items-center justify-center rounded-full bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)] transition-colors"
            title="Search schemes"
            aria-label="Search schemes"
          >
            <Search className="h-4 w-4" />
          </Link>

          {/* Notifications */}
          <div className="relative">
            <button
              onClick={() => setNotificationsOpen(prev => !prev)}
              className={`flex h-10 w-10 items-center justify-center rounded-full transition-colors relative ${
                notificationsOpen
                  ? 'bg-[#5865f2] text-white'
                  : 'bg-[var(--card-subtle)] text-[var(--text-primary)] hover:bg-[var(--border-subtle)]'
              }`}
              title="Notifications"
              aria-label="Toggle notifications"
            >
              <Bell className="h-4 w-4" />
              {unreadCount > 0 && (
                <span className="absolute -top-0.5 -right-0.5 min-w-4 h-4 px-1 rounded-full bg-[#4f5be8] text-white text-[10px] font-bold flex items-center justify-center">
                  {unreadCount}
                </span>
              )}
            </button>

            {notificationsOpen && (
              <>
                <div
                  className="fixed inset-0 z-40"
                  onClick={() => setNotificationsOpen(false)}
                />
                <div className="absolute right-0 mt-3 w-80 sm:w-96 rounded-[24px] bg-[var(--card-bg)] border border-[var(--border-subtle)] shadow-xl z-50 overflow-hidden">
                  <div className="p-4 border-b border-[var(--border-subtle)] flex items-center justify-between bg-[var(--card-subtle)]">
                    <div className="flex items-center gap-2">
                      <span className="font-semibold text-sm text-[var(--text-primary)]">Notifications</span>
                      {unreadCount > 0 && (
                        <span className="burple-badge px-2.5 py-0.5 text-xs font-semibold">
                          {unreadCount} new
                        </span>
                      )}
                    </div>
                    {unreadCount > 0 && (
                      <button
                        onClick={markAllAsRead}
                        className="text-xs font-semibold text-[var(--accent-burple-text)] hover:underline"
                      >
                        Mark all as read
                      </button>
                    )}
                  </div>

                  <div className="max-h-80 overflow-y-auto divide-y divide-[var(--border-subtle)]">
                    {notifications.map(n => (
                      <Link
                        key={n.id}
                        href={n.link}
                        onClick={() => {
                          markAsRead(n.id);
                          setNotificationsOpen(false);
                        }}
                        className={`p-4 flex items-start gap-3 hover:bg-[var(--card-hover)] transition-colors block ${
                          n.unread ? 'bg-[#5865f2]/[0.05] dark:bg-[#5865f2]/10' : ''
                        }`}
                      >
                        <span
                          className="w-2.5 h-2.5 rounded-full mt-1.5 shrink-0"
                          style={{ backgroundColor: n.color }}
                        />
                        <div className="flex-1 min-w-0">
                          <div className="flex items-center justify-between gap-1 mb-0.5">
                            <p className={`text-xs truncate ${n.unread ? 'font-semibold text-[var(--text-primary)]' : 'font-medium text-[var(--text-secondary)]'}`}>
                              {n.title}
                            </p>
                            <span className="text-[11px] text-[var(--text-muted)] shrink-0">{n.time}</span>
                          </div>
                          <p className="text-xs text-[var(--text-secondary)] line-clamp-2 leading-relaxed">
                            {n.desc}
                          </p>
                        </div>
                      </Link>
                    ))}
                  </div>

                  <div className="p-3 border-t border-[var(--border-subtle)] bg-[var(--card-subtle)] text-center">
                    <Link
                      href="/search"
                      onClick={() => setNotificationsOpen(false)}
                      className="text-xs font-semibold text-[var(--accent-burple-text)] hover:underline"
                    >
                      Browse All Opportunities →
                    </Link>
                  </div>
                </div>
              </>
            )}
          </div>

          <Link
            href="/onboarding"
            className="hidden sm:inline-flex items-center gap-2 wise-btn-primary px-4 py-2 text-sm"
          >
            <span className="inline-flex h-5 w-5 items-center justify-center rounded-full bg-white/20 text-white text-[11px] font-bold uppercase">
              {currentProfile?.name ? currentProfile.name.charAt(0) : 'C'}
            </span>
            <span>{currentProfile?.name ? currentProfile.name.split(' ')[0] : 'Profile'}</span>
          </Link>

          <button
            onClick={() => setMobileMenuPath(mobileMenuOpen ? null : pathname)}
            className="md:hidden flex h-10 w-10 items-center justify-center rounded-full bg-[var(--card-subtle)] text-[var(--text-primary)]"
            title="Toggle Menu"
            aria-label="Toggle navigation menu"
          >
            {mobileMenuOpen ? <X className="h-4 w-4" /> : <Menu className="h-4 w-4" />}
          </button>
        </div>
      </div>

      {mobileMenuOpen && (
        <nav className="md:hidden px-4 pb-4 pt-2 border-t border-[var(--border-subtle)] bg-[var(--panel-bg)]">
          <div className="flex flex-col gap-1.5">
            {navItems.map((item) => {
              const isActive = pathname === item.href;
              return (
                <Link
                  key={item.href}
                  href={item.href}
                  onClick={() => setMobileMenuPath(null)}
                  className={`px-4 py-3 rounded-[16px] text-sm font-semibold transition-colors flex items-center justify-between ${
                    isActive
                      ? 'bg-[var(--accent-burple-badge-bg)] text-[var(--accent-burple-text)]'
                      : 'text-[var(--text-primary)] hover:bg-[var(--card-subtle)]'
                  }`}
                >
                  <span>{item.label}</span>
                  {isActive && <span className="text-xs font-semibold">Active</span>}
                </Link>
              );
            })}
          </div>
        </nav>
      )}
    </header>
  );
}
