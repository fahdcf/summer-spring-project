import { clerkMiddleware } from "@clerk/nextjs/server";
import createMiddleware from "next-intl/middleware";
import { NextResponse, type NextFetchEvent, type NextRequest } from "next/server";
import {getLocaleFromPathname, getLocalizedPath, locales} from "@/lib/i18n";
import {routing} from "@/i18n/routing";

const handleI18nRouting = createMiddleware(routing);

const protectedRoutePattern = new RegExp(
  `^/(?:${locales.join("|")})/(?:onboarding|supplier|establishment|admin)(?:/.*)?$`,
);

const withClerk = clerkMiddleware(
  async (auth, req) => {
    const { pathname } = req.nextUrl;

    if (pathname.startsWith("/api") || pathname.startsWith("/trpc")) {
      return NextResponse.next();
    }

    if (protectedRoutePattern.test(pathname)) {
      await auth.protect();
    }

    return handleI18nRouting(req);
  },
  (req) => {
    const locale = getLocaleFromPathname(req.nextUrl.pathname) ?? routing.defaultLocale;

    return {
      signInUrl: getLocalizedPath(locale, "/auth/sign-in"),
      signUpUrl: getLocalizedPath(locale, "/auth/sign-up"),
      clockSkewInMs: 120_000,
    };
  },
);

export default function proxy(request: NextRequest, event: NextFetchEvent) {
  const publicMarketplace = /^\/(?:(?:en|fr|ar)\/)?marketplace(?:\/.*)?$/.test(request.nextUrl.pathname);
  const hasClerkSession = request.cookies.getAll().some(({ name }) => name.startsWith("__session") || name.startsWith("__clerk"));
  const isClerkHandshake = request.nextUrl.searchParams.has("__clerk_handshake");
  if (publicMarketplace && !hasClerkSession && !isClerkHandshake && !request.headers.has("authorization")) {
    return handleI18nRouting(request);
  }
  return withClerk(request, event);
}

export const config = {
  matcher: ["/((?!_next|.*\\..*).*)", "/(api|trpc)(.*)", "/__clerk/:path*"],
};
