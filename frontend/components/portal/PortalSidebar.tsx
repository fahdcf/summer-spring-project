'use client';

import { useUser } from '@clerk/nextjs';
import { FolderTree, LayoutDashboard, Package, ShoppingCart, Store, UtensilsCrossed, X } from 'lucide-react';
import Link from 'next/link';
import { usePathname } from 'next/navigation';

import { type Locale, portalTranslations } from '@/lib/locales';

export type PortalKind = 'supplier' | 'establishment';
type PortalSidebarProps = { locale: Locale; portal: PortalKind; open: boolean; onClose: () => void };

export function PortalSidebar({ locale, portal, open, onClose }: PortalSidebarProps) {
  const translations = portalTranslations[locale];
  const pathname = usePathname();
  const { user } = useUser();
  const dashboardPath = `/${locale}/${portal}/dashboard`;
  const metadataOrganizationName = user?.publicMetadata?.organizationName;
  const organizationName = typeof metadataOrganizationName === 'string' && metadataOrganizationName.trim() ? metadataOrganizationName : translations.organizationFallback;
  const isSupplier = portal === 'supplier';
  const spaceLabel = isSupplier ? localize(locale, 'Espace fournisseur', 'مساحة المورد', 'Supplier space') : localize(locale, 'Espace établissement', 'مساحة المؤسسة', 'Establishment space');
  const itemClass = (path: string) => {
    const isActive = pathname === path || pathname.startsWith(`${path}/`);
    return `flex items-center gap-3 rounded-xl border-s-2 px-4 py-3 text-[15px] font-medium transition-colors ${isActive ? 'border-[#ff4f16] bg-[#fff3ed] text-[#ff4f16]' : 'border-transparent text-[#4a4a4a] hover:bg-[#fff8f4] hover:text-[#ff4f16]'}`;
  };

  return (
    <aside className={`fixed inset-y-0 start-0 z-40 flex w-[280px] flex-col border-e border-[#eee8e3] bg-white px-4 py-5 shadow-[5px_0_30px_rgba(73,46,30,0.03)] transition-transform lg:translate-x-0 ${locale === 'ar' ? (open ? 'translate-x-0' : 'translate-x-full') : (open ? 'translate-x-0' : '-translate-x-full')}`}>
      <div className="flex items-center justify-between px-2">
        <Link className="flex items-center gap-3" href={dashboardPath} onClick={onClose}>
          <span className="grid size-11 place-items-center rounded-xl bg-[#ff4f16] text-white">{isSupplier ? <Store className="size-6" /> : <UtensilsCrossed className="size-6" />}</span>
          <span className="leading-none"><span className="text-[24px] font-black text-[#ff4f16]">B2B</span><span className="ms-1 text-[24px] font-black text-[#202020]">VISTA</span><span className="mt-1 block text-[9px] font-medium text-[#858585]">{localize(locale, 'Le réseau business de la restauration', 'شبكة الأعمال للمطاعم', 'The business network for restaurants')}</span></span>
        </Link>
        <button aria-label={translations.closeMenu} className="rounded-lg p-2 text-[#777] hover:bg-[#fff3ed] lg:hidden" onClick={onClose} type="button"><X className="size-5" /></button>
      </div>

      <div className="mt-9 rounded-xl border border-[#eee4de] bg-[#fffdfb] p-3.5">
        <div className="flex items-center gap-3"><span className="grid size-10 place-items-center rounded-full bg-[#ffeadf] text-[#ff4f16]">{isSupplier ? <Store className="size-5" /> : <UtensilsCrossed className="size-5" />}</span><div className="min-w-0"><p className="truncate text-sm font-bold text-[#242424]">{organizationName}</p><p className="mt-0.5 text-xs text-[#888]">{spaceLabel}</p></div></div>
      </div>

      <nav className="mt-6 space-y-2" aria-label="Portal navigation">
        <Link className={itemClass(dashboardPath)} href={dashboardPath} onClick={onClose}><LayoutDashboard className="size-5" />{translations.dashboard}</Link>
        {isSupplier ? <>
          <Link className={itemClass(`/${locale}/supplier/catalogue`)} href={`/${locale}/supplier/catalogue`} onClick={onClose}><Package className="size-5" />{translations.catalog}</Link>
          <Link className={itemClass(`/${locale}/supplier/categories`)} href={`/${locale}/supplier/categories`} onClick={onClose}><FolderTree className="size-5" />{localize(locale, 'Catégories', 'الفئات', 'Categories')}</Link>
        </> : <>
          <Link className={itemClass(`/${locale}/establishment/marketplace`)} href={`/${locale}/establishment/marketplace`} onClick={onClose}><Store className="size-5" />{translations.marketplace}</Link>
          <Link className={itemClass(`/${locale}/establishment/cart`)} href={`/${locale}/establishment/cart`} onClick={onClose}><ShoppingCart className="size-5" />{translations.cart}</Link>
        </>}
        <DisabledNavigationItem icon={<ShoppingCart className="size-5" />} label={translations.orders} status={translations.comingSoon} />
      </nav>

      <div className="mt-auto rounded-xl border border-[#eee4de] bg-[#fffdfb] px-4 py-3 text-xs leading-relaxed text-[#777]">
        <span className="font-semibold text-[#282828]">B2B VISTA</span><br />{isSupplier ? localize(locale, 'Votre espace fournisseur', 'مساحة المورد الخاصة بك', 'Your supplier workspace') : localize(locale, 'Votre espace établissement', 'مساحة مؤسستك', 'Your establishment workspace')}
      </div>
    </aside>
  );
}

function DisabledNavigationItem({ icon, label, status }: { icon: React.ReactNode; label: string; status: string }) {
  return <span aria-disabled="true" className="flex cursor-not-allowed items-center gap-3 rounded-xl px-4 py-3 text-[#aaa]">{icon}<span>{label}</span><span className="ms-auto text-[10px]">{status}</span></span>;
}

function localize(locale: Locale, fr: string, ar: string, en: string) { return locale === 'fr' ? fr : locale === 'ar' ? ar : en; }
