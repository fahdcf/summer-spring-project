import { notFound } from "next/navigation";
import { isLocale } from "@/lib/locales";
import { EstablishmentPortalShell } from "@/components/portal/establishment/EstablishmentPortalShell";

export default async function EstablishmentLayout({
  children,
  params,
}: Readonly<{
  children: React.ReactNode;
  params: Promise<{ locale: string }>;
}>) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return <EstablishmentPortalShell locale={locale}>{children}</EstablishmentPortalShell>;
}
