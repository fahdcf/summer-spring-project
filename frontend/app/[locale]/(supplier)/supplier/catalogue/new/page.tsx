import { notFound } from "next/navigation";

import { ProductForm } from "@/components/catalogue/products/ProductForm";
import { isLocale } from "@/lib/locales";

export default async function NewSupplierProductPage({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return <ProductForm locale={locale} />;
}
