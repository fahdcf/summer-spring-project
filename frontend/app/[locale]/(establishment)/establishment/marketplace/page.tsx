import { notFound } from "next/navigation";
import { getTranslations, setRequestLocale } from "next-intl/server";
import { defaultLocale, getDirection, isLocale, type Locale } from "@/lib/i18n";
import { EstablishmentMarketplacePageClient } from "@/components/marketplace/establishment/EstablishmentMarketplacePageClient";

type EstablishmentMarketplacePageProps = {
  params: Promise<{ locale: string }>;
  searchParams: Promise<{ page?: string; supplierId?: string }>;
};

export async function generateMetadata({
  params,
}: Readonly<{ params: Promise<{ locale: string }> }>) {
  const { locale: rawLocale } = await params;
  const locale: Locale = isLocale(rawLocale) ? rawLocale : defaultLocale;

  const t = await getTranslations({ locale, namespace: "marketplace" });
  return {
    title: `${t("pageTitle")} | B2B VISTA`,
    description: t("pageDescription"),
  };
}

export default async function EstablishmentMarketplacePage({
  params,
  searchParams,
}: EstablishmentMarketplacePageProps) {
  const { locale: rawLocale } = await params;
  const { page = "1", supplierId } = await searchParams;

  if (!isLocale(rawLocale)) {
    notFound();
  }

  const locale = rawLocale;
  setRequestLocale(locale);

  const initialPage = Math.max(parseInt(page, 10) || 1, 1);

  return (
    <main
      className="min-h-screen bg-[radial-gradient(circle_at_top,_rgba(255,91,22,0.12),_transparent_30%),linear-gradient(180deg,_#fffdfb_0%,_#f7f1ea_100%)] text-slate-950"
      dir={getDirection(locale)}
      lang={locale}
    >
      <EstablishmentMarketplacePageClient
        locale={locale}
        initialPage={initialPage}
        supplierId={supplierId}
      />
    </main>
  );
}
