import { notFound } from "next/navigation";

import { ProductEditPage } from "@/components/catalogue/products/ProductEditPage";
import { isLocale } from "@/lib/locales";

export default async function EditSupplierProductPage({ params }: { params: Promise<{ locale: string; id: string }> }) {
  const { locale, id } = await params;
  if (!isLocale(locale)) notFound();
  return <ProductEditPage locale={locale} productId={id} />;
}
