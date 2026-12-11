'use client';

import React, { useState, useEffect, useRef } from 'react';
import { MessageCircle, X, Send, Loader2, ExternalLink, Copy, Check } from 'lucide-react';
import { UserProfile } from '@/lib/types';
import { API_BASE_URL } from '@/lib/api';

export interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  timestamp: number;
  source?: 'gemini' | 'rule_fallback';
  schemes?: Array<{ name: string; matchScore: number }>;
}

interface ChatbotWidgetProps {
  currentProfile?: UserProfile | null;
}

const QUICK_SUGGESTIONS = [
  { text: 'Which schemes match me?', icon: '🎯' },
  { text: 'How do I apply?', icon: '📝' },
  { text: 'What documents needed?', icon: '📋' },
  { text: 'What are benefits?', icon: '💰' },
];

function nowTimestamp(): number {
  return Date.now();
}

export function ChatbotWidget({ currentProfile }: ChatbotWidgetProps) {
  const [isOpen, setIsOpen] = useState(false);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [inputValue, setInputValue] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [copiedId, setCopiedId] = useState<string | null>(null);
  const messagesEndRef = useRef<HTMLDivElement>(null);
  const [sessionId] = useState(() => `chat_${Date.now()}_${Math.random().toString(36).slice(2)}`);

  useEffect(() => {
    Promise.resolve().then(() => {
      const stored = sessionStorage.getItem(`suchakAI_chat_${sessionId}`);
      if (stored) {
        try {
          setMessages(JSON.parse(stored));
        } catch {
          // Ignore parse errors
        }
      }
    });
  }, [sessionId]);

  useEffect(() => {
    if (messages.length > 0) {
      sessionStorage.setItem(`suchakAI_chat_${sessionId}`, JSON.stringify(messages));
    }
  }, [messages, sessionId]);

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth' });
  }, [messages]);

  const handleCopyMessage = (id: string, content: string) => {
    navigator.clipboard.writeText(content);
    setCopiedId(id);
    setTimeout(() => setCopiedId(null), 2000);
  };

  const submitMessage = async (text: string) => {
    const cleanText = text.trim();
    if (!cleanText || !currentProfile) return;

    const ts = nowTimestamp();
    const userMessage: ChatMessage = {
      id: `msg_${ts}`,
      role: 'user',
      content: cleanText,
      timestamp: ts,
    };

    setMessages(prev => [...prev, userMessage]);
    setInputValue('');
    setLoading(true);
    setError(null);

    try {
      const response = await fetch(`${API_BASE_URL}/api/chat`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          message: userMessage.content,
          profile: currentProfile,
          conversationId: sessionId,
        }),
      });

      if (!response.ok) {
        const errorData = await response.json().catch(() => ({ error: 'Unknown error' }));
        throw new Error(errorData.error || `HTTP ${response.status}`);
      }

      const data = await response.json();

      const replyTs = nowTimestamp();
      const assistantMessage: ChatMessage = {
        id: `msg_${replyTs + 1}`,
        role: 'assistant',
        content: data.response,
        timestamp: replyTs,
        source: data.source || 'gemini',
        schemes: data.schemes || [],
      };

      setMessages(prev => [...prev, assistantMessage]);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Failed to get response';
      setError(errorMessage);

      const errTs = nowTimestamp();
      const errorMsg: ChatMessage = {
        id: `msg_${errTs + 1}`,
        role: 'assistant',
        content: `I apologize, but I encountered an error: ${errorMessage}. Please try again or check your internet connection.`,
        timestamp: errTs,
      };
      setMessages(prev => [...prev, errorMsg]);
    } finally {
      setLoading(false);
    }
  };

  const handleQuickSuggestion = (suggestion: string) => {
    submitMessage(suggestion);
  };

  const handleSendMessage = async (e: React.FormEvent) => {
    e.preventDefault();
    submitMessage(inputValue);
  };

  return (
    <>
      <button
        onClick={() => setIsOpen(!isOpen)}
        className="fixed bottom-6 right-6 z-40 flex items-center justify-center w-14 h-14 rounded-full shadow-lg shadow-[#5865f2]/35 bg-[#5865f2] hover:bg-[#4752c4] text-white transition-all duration-200"
        title={isOpen ? 'Close Chat' : 'Open Chat'}
        aria-label={isOpen ? 'Close chatbot' : 'Open chatbot'}
      >
        {isOpen ? (
          <X className="w-6 h-6" />
        ) : (
          <MessageCircle className="w-6 h-6" />
        )}
      </button>

      {isOpen && (
        <div className="fixed bottom-24 right-6 z-40 w-96 max-w-[calc(100vw-48px)] h-[580px] rounded-[24px] border border-[var(--border-subtle)] bg-[var(--card-bg)] shadow-2xl flex flex-col overflow-hidden">

          {/* Midnight Burple Header */}
          <div className="flex-shrink-0 bg-[#161830] text-white px-6 py-4 flex items-center justify-between border-b border-[#2d3263]">
            <div>
              <h3 className="text-sm font-semibold tracking-tight text-[#8b95ff]">SuchakAI Assistant</h3>
              <p className="text-xs text-[#e8eaf6]/75">Ask about schemes for {currentProfile?.name || 'you'}</p>
            </div>
            <button
              onClick={() => setIsOpen(false)}
              className="rounded-full p-1.5 text-[#e8eaf6]/70 hover:text-white transition-colors"
              aria-label="Close chat panel"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          <div className="flex-1 overflow-y-auto px-5 py-4 space-y-4 bg-[var(--card-subtle)]">
            {messages.length === 0 ? (
              <div className="h-full flex flex-col items-center justify-center text-center gap-4 px-2">
                <div className="w-12 h-12 rounded-full bg-[var(--accent-burple-badge-bg)] text-[var(--accent-burple)] flex items-center justify-center">
                  <MessageCircle className="w-6 h-6" />
                </div>
                <div>
                  <p className="text-base font-semibold text-[var(--text-primary)]">Welcome to SuchakAI</p>
                  <p className="text-xs text-[var(--text-secondary)] mt-1">
                    Ask me anything about government schemes, eligibility, benefits, or application procedures.
                  </p>
                </div>
                <div className="w-full space-y-2">
                  {QUICK_SUGGESTIONS.map((sugg, idx) => (
                    <button
                      key={idx}
                      onClick={() => handleQuickSuggestion(sugg.text)}
                      className="w-full text-left px-4 py-2.5 rounded-xl bg-[var(--card-bg)] border border-[var(--border-subtle)] text-xs font-semibold text-[var(--text-primary)] hover:border-[var(--border-highlight)] transition-colors"
                    >
                      <span className="mr-2">{sugg.icon}</span>
                      {sugg.text}
                    </button>
                  ))}
                </div>
              </div>
            ) : (
              <>
                {messages.map((msg) => (
                  <div
                    key={msg.id}
                    className={`flex ${msg.role === 'user' ? 'justify-end' : 'justify-start'}`}
                  >
                    <div
                      className={`max-w-[85%] px-4 py-3 rounded-2xl text-sm group ${
                        msg.role === 'user'
                          ? 'bg-[#5865f2] text-white font-medium'
                          : 'bg-[var(--card-bg)] text-[var(--text-primary)] border border-[var(--border-subtle)]'
                      }`}
                    >
                      <p className="whitespace-pre-wrap break-words leading-relaxed">{msg.content}</p>

                      {msg.schemes && msg.schemes.length > 0 && (
                        <div className="flex flex-wrap gap-1.5 mt-2.5 pt-2 border-t border-[var(--border-subtle)]">
                          {msg.schemes.slice(0, 3).map((scheme, idx) => (
                            <span
                              key={idx}
                              className="burple-badge inline-flex items-center gap-1 px-2.5 py-0.5 text-[11px] font-semibold"
                            >
                              {scheme.matchScore}%
                            </span>
                          ))}
                        </div>
                      )}

                      <div className="flex items-center justify-between gap-2 mt-2">
                        {msg.source === 'rule_fallback' ? (
                          <span className="text-[11px] opacity-75">Rules Engine</span>
                        ) : <span />}
                        <button
                          onClick={() => handleCopyMessage(msg.id, msg.content)}
                          className="p-1 opacity-0 group-hover:opacity-100 hover:bg-black/10 rounded text-xs transition-opacity"
                          title="Copy message"
                        >
                          {copiedId === msg.id ? (
                            <Check className="w-3.5 h-3.5 text-[#16a34a]" />
                          ) : (
                            <Copy className="w-3.5 h-3.5" />
                          )}
                        </button>
                      </div>
                    </div>
                  </div>
                ))}
                {loading && (
                  <div className="flex justify-start">
                    <div className="bg-[var(--card-bg)] border border-[var(--border-subtle)] px-4 py-3 rounded-2xl flex items-center gap-2">
                      <Loader2 className="w-4 h-4 text-[var(--accent-burple)] animate-spin" />
                      <p className="text-sm text-[var(--text-secondary)]">Thinking...</p>
                    </div>
                  </div>
                )}
                <div ref={messagesEndRef} />
              </>
            )}
          </div>

          {error && (
            <div className="flex-shrink-0 px-5 py-2 bg-[var(--negative-surface)] border-t border-[var(--negative-border)] text-xs text-[var(--negative-text)]">
              {error}
            </div>
          )}

          <form
            onSubmit={handleSendMessage}
            className="flex-shrink-0 border-t border-[var(--border-subtle)] bg-[var(--card-bg)] p-4"
          >
            <div className="flex gap-2 items-center">
              <input
                type="text"
                value={inputValue}
                onChange={(e) => setInputValue(e.target.value)}
                placeholder="Ask about schemes..."
                disabled={loading || !currentProfile}
                className="flex-1 wise-input px-4 py-2.5 text-sm disabled:opacity-50"
              />
              <button
                type="submit"
                disabled={loading || !inputValue.trim() || !currentProfile}
                className="flex items-center justify-center w-10 h-10 rounded-full wise-btn-primary disabled:opacity-50 shrink-0"
                title="Send message"
              >
                {loading ? (
                  <Loader2 className="w-4 h-4 animate-spin" />
                ) : (
                  <Send className="w-4 h-4" />
                )}
              </button>
            </div>
            {!currentProfile && (
              <p className="text-xs text-[var(--text-secondary)] mt-2 text-center">
                Please{' '}
                <a href="/onboarding" className="font-semibold text-[var(--accent-burple-text)] underline inline-flex items-center gap-1">
                  complete your profile <ExternalLink className="w-3 h-3" />
                </a>{' '}
                to chat
              </p>
            )}
          </form>
        </div>
      )}
    </>
  );
}
