import { notFound } from "next/navigation";
import { CommissionPage } from "@/components/admin/CommissionPage";
import { isLocale } from "@/lib/locales";

export default async function Page({ params }: { params: Promise<{ locale: string }> }) {
  const { locale } = await params;
  if (!isLocale(locale)) notFound();
  return <CommissionPage locale={locale} />;
}
