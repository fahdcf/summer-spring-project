import "server-only";

import { auth, currentUser } from "@clerk/nextjs/server";
import { getLocalizedPath, type Locale } from "@/lib/i18n";

type OrganizationType = "SUPPLIER" | "ESTABLISHMENT";

export async function getSignedInDestination(locale: Locale) {
  const { userId, sessionClaims } = await auth();

  if (!userId) return null;

  let organizationType = readOrganizationType(sessionClaims);

  // Public metadata can be newer than the current session token immediately
  // after onboarding, so use Clerk's user record as the reliable fallback.
  if (!organizationType) {
    const user = await currentUser();
    organizationType = readOrganizationType(user?.publicMetadata);
  }

  if (organizationType === "ESTABLISHMENT") {
    return getLocalizedPath(locale, "/establishment/dashboard");
  }

  if (organizationType === "SUPPLIER") {
    return getLocalizedPath(locale, "/supplier/dashboard");
  }

  return getLocalizedPath(locale, "/onboarding");
}

function readOrganizationType(value: unknown): OrganizationType | null {
  if (!value || typeof value !== "object") return null;

  const record = value as Record<string, unknown>;
  const directValue = record.organizationType;

  if (directValue === "SUPPLIER" || directValue === "ESTABLISHMENT") {
    return directValue;
  }

  for (const key of ["public_metadata", "publicMetadata", "metadata"] as const) {
    const nested = readOrganizationType(record[key]);
    if (nested) return nested;
  }

  return null;
}
