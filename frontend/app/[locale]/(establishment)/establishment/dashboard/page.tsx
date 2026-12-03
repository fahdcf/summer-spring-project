import { notFound } from 'next/navigation';

import { EstablishmentDashboard } from '@/components/portal/establishment/EstablishmentDashboard';
import { isLocale } from '@/lib/locales';

export default async function EstablishmentDashboardPage({
  params,
}: {
  params: Promise<{ locale: string }>;
}) {
  const { locale } = await params;

  if (!isLocale(locale)) {
    notFound();
  }

  return <EstablishmentDashboard locale={locale} />;
}
