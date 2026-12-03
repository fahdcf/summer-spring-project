import { PortalShell } from '@/components/portal/PortalShell';
import { type Locale } from '@/lib/locales';

type SupplierPortalShellProps = {
  children: React.ReactNode;
  locale: Locale;
};

export function SupplierPortalShell({ children, locale }: SupplierPortalShellProps) {
  return <PortalShell locale={locale} portal="supplier">{children}</PortalShell>;
}
