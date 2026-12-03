import { notFound } from "next/navigation";
import { OrderList } from "@/components/orders/Orders";
import { isLocale } from "@/lib/locales";

export default async function Page({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return <OrderList locale={locale} portal="establishment" />;
}
