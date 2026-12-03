"use client";

import { useAuth } from "@clerk/nextjs";
import { useState } from "react";
import { Provider } from "react-redux";

import { useOnboardingGuard } from "@/hooks/useOnboardingGuard";
import { createStore } from "@/src/app/store";

export function Providers({ children }: { children: React.ReactNode }) {
  const { sessionId } = useAuth();
  return <SessionStore key={sessionId ?? "guest"}>{children}</SessionStore>;
}

function SessionStore({ children }: { children: React.ReactNode }) {
  const [store] = useState(createStore);
  return <Provider store={store}><OnboardingGuard>{children}</OnboardingGuard></Provider>;
}

function OnboardingGuard({ children }: { children: React.ReactNode }) {
  useOnboardingGuard();
  return children;
}
