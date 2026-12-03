'use client';

import { useUser } from '@clerk/nextjs';
import { usePathname, useRouter } from 'next/navigation';
import { useEffect } from 'react';
import { useMe } from '@/hooks/useMe';
import {
  defaultLocale,
  getLocaleFromPathname,
  getLocalizedPath,
} from '@/lib/i18n';

export function useOnboardingGuard() {
  const router = useRouter();
  const pathname = usePathname();
  const { isLoaded, isSignedIn } = useUser();
  const meQuery = useMe();

  const locale = getLocaleFromPathname(pathname) ?? defaultLocale;
  const isOnboardingRoute = pathname.startsWith(getLocalizedPath(locale, '/onboarding'));
  const isSupplierRoute = pathname.startsWith(getLocalizedPath(locale, '/supplier'));
  const isEstablishmentRoute = pathname.startsWith(getLocalizedPath(locale, '/establishment'));
  const isPortalRoute = isSupplierRoute || isEstablishmentRoute;

  const isAuthRoute = pathname.includes('/auth/sign-in') || pathname.includes('/auth/sign-up');

  // Track the root home route safely with localized trailing slash compatibility
  const homePath = getLocalizedPath(locale, '/');
  const normalizedPath = pathname.endsWith('/') && pathname !== '/' ? pathname.slice(0, -1) : pathname;
  const normalizedHomePath = homePath.endsWith('/') && homePath !== '/' ? homePath.slice(0, -1) : homePath;
  const isHomeRoute = normalizedPath === normalizedHomePath;

  const error = meQuery.error as { status?: number; data?: { code?: string } } | undefined;

  // Shield evaluation from stale cached 409 errors while background sync runs
  const onboardingRequired =
    !meQuery.isFetching &&
    !meQuery.isLoading &&
    meQuery.isError &&
    (error?.status === 409 || error?.data?.code === 'ONBOARDING_REQUIRED');

  const dashboardPath = getLocalizedPath(
    locale,
    meQuery.data?.role === 'SUPERADMIN' ? '/admin/commission' : meQuery.data?.organizationType === 'ESTABLISHMENT'
      ? '/establishment/dashboard'
      : '/supplier/dashboard',
  );

  // 🛡️ ENHANCED: Keeps the loading screen visible while processing redirects
  const isChecking =
    (isPortalRoute && ((isLoaded && isSignedIn && (meQuery.isLoading || meQuery.isFetching)) || onboardingRequired)) ||
    ((isHomeRoute || isAuthRoute) && isLoaded && isSignedIn &&
      (meQuery.isLoading || meQuery.isFetching || meQuery.isSuccess || onboardingRequired));

  useEffect(() => {
    if (!isLoaded || !isSignedIn) {
      return;
    }

    // 1. AUTO-FORWARD FROM HOMEPAGE OR AUTH PAGES:
    // If user lands on home page or auth page and is already onboarded, send to dashboard
    if ((isHomeRoute || isAuthRoute) && meQuery.isSuccess) {
      router.replace(dashboardPath);
      return;
    }

    // A Clerk user without a B2B VISTA profile must finish onboarding before
    // the backend can resolve a dashboard.
    if ((isHomeRoute || isAuthRoute) && onboardingRequired) {
      router.replace(getLocalizedPath(locale, '/onboarding'));
      return;
    }

    // 2. If user completes onboarding forms successfully, forward them straight to their workspace
    if (isOnboardingRoute && meQuery.isSuccess) {
      router.replace(dashboardPath);
      return;
    }

    if (isOnboardingRoute) {
      return;
    }

    // 3. If onboarding is truly required, return them safely back to the onboarding page
    if (onboardingRequired && isPortalRoute) {
      router.replace(getLocalizedPath(locale, '/onboarding'));
      return;
    }

    // 4. ROLE GUARDS - Restrict cross-portal URLs
    if (meQuery.isSuccess && isPortalRoute) {
      const userOrgType = meQuery.data?.organizationType;

      if (isSupplierRoute && userOrgType !== 'SUPPLIER') {
        router.replace(getLocalizedPath(locale, '/establishment/dashboard'));
      } else if (isEstablishmentRoute && userOrgType !== 'ESTABLISHMENT') {
        router.replace(getLocalizedPath(locale, '/supplier/dashboard'));
      }
    }
  }, [
    isLoaded,
    isSignedIn,
    onboardingRequired,
    router,
    isOnboardingRoute,
    isPortalRoute,
    isSupplierRoute,
    isEstablishmentRoute,
    isHomeRoute,
    isAuthRoute,
    locale,
    meQuery.isSuccess,
    meQuery.isFetching,
    meQuery.isLoading,
    meQuery.data?.organizationType,
    dashboardPath,
  ]);

  return { isChecking };
}
