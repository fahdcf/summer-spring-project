import "server-only";

import { currentUser } from "@clerk/nextjs/server";
import { redirect } from "next/navigation";

import { getLocalizedPath, type Locale } from "@/lib/i18n";

type OrganizationType = "SUPPLIER" | "ESTABLISHMENT";

export async function ensureEstablishmentPortalAccess(locale: Locale) {
  const user = await currentUser();
  const organizationType = readOrganizationType(user?.publicMetadata);

  if (organizationType === "ESTABLISHMENT") {
    return;
  }

  if (organizationType === "SUPPLIER") {
    redirect(getLocalizedPath(locale, "/supplier/dashboard"));
  }

  redirect(getLocalizedPath(locale, "/onboarding"));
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
