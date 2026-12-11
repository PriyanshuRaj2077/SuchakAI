import { type NextRequest, NextResponse } from 'next/server';
import { updateSession } from '@/lib/supabase/middleware';

export async function middleware(request: NextRequest) {
  const { pathname } = request.nextUrl;
  const { response, user, supabaseConfigured } = await updateSession(request);

  // Protect /dashboard — redirect to /auth if neither logged in nor in guest mode
  if (pathname.startsWith('/dashboard') && supabaseConfigured) {
    const hasGuestSession = request.cookies.get('suchakai_guest_session')?.value === 'true';
    if (!user && !hasGuestSession) {
      return NextResponse.redirect(new URL('/auth', request.url));
    }
  }

  return response;
}

export const config = {
  matcher: [
    '/((?!_next/static|_next/image|favicon.ico|.*\\.(?:svg|png|jpg|jpeg|gif|webp)$).*)',
  ],
};
