import { notFound } from "next/navigation";
import { isLocale } from "@/lib/locales";
import { SupplierPortalShell } from "@/components/portal/supplier/SupplierPortalShell";

export default async function SupplierLayout({
  children,
  params,
}: Readonly<{
  children: React.ReactNode;
  params: Promise<{ locale: string }>;
}>) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();

  // The client onboarding guard checks the API, which is the source of truth.
  // Clerk session claims can be stale immediately after onboarding and must not
  // issue a competing server-side redirect here.
  return (
    <SupplierPortalShell locale={locale}>
      {children}
    </SupplierPortalShell>
  );
}
