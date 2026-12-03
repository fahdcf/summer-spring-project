import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { setRequestLocale } from "next-intl/server";

import { ProductDetailView, type MarketplaceProductDetail } from "@/components/marketplace/ProductDetailView";
import { defaultLocale, getDirection, isLocale, type Locale } from "@/lib/i18n";

type ProductDetailPageProps = {
  params: Promise<{ locale: string; id: string }>;
};

export const dynamic = "force-dynamic";

export async function generateMetadata({
  params,
}: Readonly<{ params: Promise<{ locale: string; id: string }> }>): Promise<Metadata> {
  const { locale: rawLocale, id } = await params;
  const locale: Locale = isLocale(rawLocale) ? rawLocale : defaultLocale;
  const product = await fetchMarketplaceProduct(locale, id);

  if (!product) {
    return {
      title: "Marketplace",
    };
  }

  return {
    title: `${product.title} | Marketplace`,
    description: product.description ?? product.organizationName,
  };
}

export default async function ProductDetailPage({ params }: ProductDetailPageProps) {
  const { locale: rawLocale, id } = await params;

  if (!isLocale(rawLocale)) {
    notFound();
  }

  const locale = rawLocale;
  setRequestLocale(locale);
  const product = await fetchMarketplaceProduct(locale, id);

  if (!product) {
    notFound();
  }

  return (
    <main
      className="min-h-screen bg-[radial-gradient(circle_at_top,_rgba(255,91,22,0.12),_transparent_30%),linear-gradient(180deg,_#fffdfb_0%,_#f7f1ea_100%)] text-slate-950"
      dir={getDirection(locale)}
      lang={locale}
    >
      <ProductDetailView
        backPath="/marketplace"
        locale={locale}
        product={product}
      />
    </main>
  );
}

async function fetchMarketplaceProduct(locale: Locale, id: string) {
  const response = await fetch(`${getApiBaseUrl()}/api/v1/marketplace/products/${id}?locale=${locale}`, {
    cache: "no-store",
  });

  if (response.status === 404) {
    return null;
  }

  if (!response.ok) {
    throw new Error(`Failed to load marketplace product ${id}`);
  }

  return (await response.json()) as MarketplaceProductDetail;
}

function getApiBaseUrl() {
  return (process.env.SERVER_API_URL ?? process.env.NEXT_PUBLIC_API_URL ?? "http://localhost:8080").replace(/\/$/, "");
}
