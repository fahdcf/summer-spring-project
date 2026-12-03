"use client";

import { useUser } from "@clerk/nextjs";
import { useMeQuery } from "@/src/redux/baseApi";

export function useMe() {
  const { isLoaded, isSignedIn } = useUser();

  return useMeQuery(undefined, {
    skip: !isLoaded || !isSignedIn,
  });
}
