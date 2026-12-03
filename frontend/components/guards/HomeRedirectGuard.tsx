'use client';

import { useOnboardingGuard } from "@/hooks/useOnboardingGuard";

export function HomeRedirectGuard() {
  const { isChecking } = useOnboardingGuard();

  if (!isChecking) return null;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/80 backdrop-blur-sm">
      <div className="h-8 w-8 animate-spin rounded-full border-2 border-cyan-500 border-t-transparent" />
    </div>
  );
}
