import { notFound } from "next/navigation";
import { setRequestLocale } from "next-intl/server";

import { CartPageClient } from "@/components/cart/CartPageClient";
import { getDirection, isLocale } from "@/lib/i18n";

export async function generateMetadata({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) return {};
  return { title: `${locale === "fr" ? "Votre panier" : locale === "ar" ? "سلتك" : "Your cart"} | B2B VISTA` };
}

export default async function EstablishmentCartPage({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  setRequestLocale(locale);
  return (
    <main dir={getDirection(locale)} lang={locale}>
      <CartPageClient locale={locale} />
    </main>
  );
}
