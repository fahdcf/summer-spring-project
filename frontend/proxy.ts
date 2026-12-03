import { clerkMiddleware } from "@clerk/nextjs/server";
import createMiddleware from "next-intl/middleware";
import {NextResponse} from "next/server";
import {getLocaleFromPathname, getLocalizedPath, locales} from "@/lib/i18n";
import {routing} from "@/i18n/routing";

const handleI18nRouting = createMiddleware(routing);

const protectedRoutePattern = new RegExp(
  `^/(?:${locales.join("|")})/(?:onboarding|supplier|establishment|admin)(?:/.*)?$`,
);

export default clerkMiddleware(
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

export const config = {
  matcher: ["/((?!_next|.*\\..*).*)", "/(api|trpc)(.*)", "/__clerk/:path*"],
};
