import type { Metadata } from "next";
import { getTranslations, setRequestLocale } from "next-intl/server";
import { notFound } from "next/navigation";
import { MarketplacePageClient } from "@/components/marketplace/MarketplacePageClient";
import { defaultLocale, getDirection, isLocale, type Locale } from "@/lib/i18n";

export const dynamic = "force-dynamic";

type MarketplacePageProps = {
  params: Promise<{ locale: string }>;
  searchParams: Promise<{ page?: string; supplierId?: string }>;
};

export async function generateMetadata({
  params,
}: Readonly<{ params: Promise<{ locale: string }> }>): Promise<Metadata> {
  const { locale: rawLocale } = await params;
  const locale: Locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  const t = await getTranslations({ locale, namespace: "marketplace" });

  return {
    title: t("pageTitle"),
    description: t("pageDescription"),
  };
}

export default async function MarketplacePage({ params, searchParams }: MarketplacePageProps) {
  const { locale: rawLocale } = await params;
  const { page: pageParam, supplierId } = await searchParams;

  if (!isLocale(rawLocale)) {
    notFound();
  }

  const locale = rawLocale;
  setRequestLocale(locale);

  const initialPage = Math.max(Number.parseInt(pageParam ?? "1", 10) || 1, 1);

  return (
    <main
      className="min-h-screen bg-[radial-gradient(circle_at_top,_rgba(255,91,22,0.14),_transparent_34%),linear-gradient(180deg,_#fffdfb_0%,_#f8f4ef_100%)] text-slate-950"
      dir={getDirection(locale)}
      lang={locale}
    >
      <MarketplacePageClient
        initialPage={initialPage}
        locale={locale}
        supplierId={supplierId}
      />
    </main>
  );
}
