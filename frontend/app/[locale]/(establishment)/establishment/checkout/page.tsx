import { notFound } from "next/navigation";
import { CheckoutPage } from "@/components/checkout/CheckoutPage";
import { isLocale } from "@/lib/locales";

export default async function Page({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return <CheckoutPage locale={locale} />;
}
