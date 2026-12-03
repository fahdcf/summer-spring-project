'use client';

import { useState } from 'react';

import { PortalHeader } from '@/components/portal/PortalHeader';
import { type PortalKind, PortalSidebar } from '@/components/portal/PortalSidebar';
import { type Locale, portalTranslations } from '@/lib/locales';

export function PortalShell({ children, locale, portal }: { children: React.ReactNode; locale: Locale; portal: PortalKind }) {
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false);
  const translations = portalTranslations[locale];
  return (
    <div className="portal-shell-root min-h-screen bg-[#fbfaf8] text-[#191919]" dir={locale === 'ar' ? 'rtl' : 'ltr'}>
      {mobileSidebarOpen ? <button aria-label={translations.closeMenu} className="fixed inset-0 z-30 bg-slate-950/75 lg:hidden" onClick={() => setMobileSidebarOpen(false)} type="button" /> : null}
      <PortalSidebar locale={locale} onClose={() => setMobileSidebarOpen(false)} open={mobileSidebarOpen} portal={portal} />
      <div className="min-h-screen lg:ms-[280px]">
        <PortalHeader locale={locale} onOpenSidebar={() => setMobileSidebarOpen(true)} portal={portal} />
        <main className="px-4 pb-8 pt-3 sm:px-7 lg:px-9">{children}</main>
      </div>
    </div>
  );
}
