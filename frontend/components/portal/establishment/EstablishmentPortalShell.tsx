import { PortalShell } from '@/components/portal/PortalShell';
import { type Locale } from '@/lib/locales';

type EstablishmentPortalShellProps = {
  children: React.ReactNode;
  locale: Locale;
};

export function EstablishmentPortalShell({ children, locale }: EstablishmentPortalShellProps) {
  return <PortalShell locale={locale} portal="establishment">{children}</PortalShell>;
}
