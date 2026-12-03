import { notFound } from "next/navigation";
import { OrderDetails } from "@/components/orders/Orders";
import { isLocale } from "@/lib/locales";

export default async function Page({ params }: { params: Promise<{ locale: string; id: string }> }) {
  const { locale, id } = await params;
  if (!isLocale(locale)) notFound();
  return <OrderDetails locale={locale} portal="establishment" id={id} />;
}
