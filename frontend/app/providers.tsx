'use client';

import { Provider } from "react-redux";
import { store } from "@/src/app/store";
import { useOnboardingGuard } from "@/hooks/useOnboardingGuard";

export function Providers({ children }: { children: React.ReactNode }) {
  return (
    <Provider store={store}>
      <OnboardingGuard>{children}</OnboardingGuard>
    </Provider>
  );
}

function OnboardingGuard({ children }: { children: React.ReactNode }) {
  useOnboardingGuard();
  return children;
}
