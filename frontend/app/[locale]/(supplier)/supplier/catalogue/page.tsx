import { notFound } from "next/navigation";

import { ProductCatalogPage } from "@/components/catalogue/products/ProductCatalogPage";
import { isLocale } from "@/lib/locales";

export default async function SupplierCataloguePage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale } = await params;

  if (!isLocale(locale)) {
    notFound();
  }

  return <ProductCatalogPage locale={locale} />;
}
