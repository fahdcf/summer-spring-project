import { notFound } from 'next/navigation';

import { SupplierDashboard } from '@/components/portal/supplier/SupplierDashboard';
import { isLocale } from '@/lib/locales';

export default async function SupplierDashboardPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale } = await params;

  if (!isLocale(locale)) {
    notFound();
  }

  return <SupplierDashboard locale={locale} />;
}
