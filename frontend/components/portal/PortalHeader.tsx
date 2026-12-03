'use client';

import { UserButton, useUser } from '@clerk/nextjs';
import { ClipboardList, FolderTree, Globe2, LayoutDashboard, Menu, Package, ShoppingCart, UtensilsCrossed } from 'lucide-react';
import { usePathname, useRouter } from 'next/navigation';

import { type Locale, portalTranslations, supportedLocales } from '@/lib/locales';
import { useMe } from '@/hooks/useMe';
import { type PortalKind } from '@/components/portal/PortalSidebar';

type PortalHeaderProps = {
  locale: Locale;
  onOpenSidebar: () => void;
  portal: PortalKind;
};

export function PortalHeader({ locale, onOpenSidebar, portal }: PortalHeaderProps) {
  const translations = portalTranslations[locale];
  const { user } = useUser();
  const pathname = usePathname();
  const { data: account } = useMe();
  const organizationName =
    readOrganizationName(account?.organizationName) ?? translations.organizationFallback;
  const page = pathname.includes('/orders')
    ? { title: translations.orders, icon: <ClipboardList className="size-5" /> }
    : getPortalPage(pathname, locale, translations.dashboard, translations.catalog, translations.cart, portal);

  return (
    <header className="sticky top-0 z-20 flex h-[82px] items-center justify-between border-b border-[#eee8e3] bg-white/95 px-4 shadow-[0_4px_18px_rgba(67,43,29,0.035)] backdrop-blur sm:px-7 lg:px-9">
      <div className="flex min-w-0 items-center gap-3">
        <button
          aria-label={translations.menu}
          className="rounded-lg p-2 text-[#555] hover:bg-[#fff0e8] lg:hidden"
          onClick={onOpenSidebar}
          type="button"
        >
          <Menu className="size-5" />
        </button>
        <span className="hidden size-10 shrink-0 place-items-center rounded-xl bg-[#fff0e8] text-[#ff4f16] sm:grid">
          {page.icon}
        </span>
        <div className="min-w-0">
          <p className="truncate text-[15px] font-extrabold text-[#262321]">{page.title}</p>
          <p className="mt-0.5 hidden truncate text-xs text-[#8a837f] sm:block">{organizationName}</p>
        </div>
      </div>
      <div className="flex items-center gap-3">
        <LanguageSwitcher locale={locale} light />
        <div className="flex items-center gap-2 rounded-xl border border-[#ece5df] bg-[#fffdfb] py-1.5 pe-3 ps-1.5 shadow-sm">
          <UserButton />
          <span className="hidden max-w-28 truncate text-xs font-bold text-[#4b4744] sm:block">
            {user?.firstName || user?.username || (locale === 'fr' ? 'Mon profil' : locale === 'ar' ? 'Ø­Ø³Ø§Ø¨ÙŠ' : 'My profile')}
          </span>
        </div>
      </div>
    </header>
  );
}

function getPortalPage(pathname: string, locale: Locale, dashboard: string, catalog: string, cart: string, portal: PortalKind) {
  if (portal === 'establishment') {
    if (pathname.includes('/cart')) {
      return { title: cart, icon: <ShoppingCart className="size-5" /> };
    }
    if (pathname.includes('/marketplace')) {
      return { title: locale === 'ar' ? 'Ø§Ù„Ø³ÙˆÙ‚' : 'Marketplace', icon: <Package className="size-5" /> };
    }

    return { title: dashboard, icon: <UtensilsCrossed className="size-5" /> };
  }

  if (pathname.includes('/categories')) {
    return {
      title: locale === 'fr' ? 'CatÃ©gories' : locale === 'ar' ? 'Ø§Ù„ÙØ¦Ø§Øª' : 'Categories',
      icon: <FolderTree className="size-5" />,
    };
  }

  if (pathname.includes('/catalogue')) {
    return { title: catalog, icon: <Package className="size-5" /> };
  }

  return { title: dashboard, icon: <LayoutDashboard className="size-5" /> };
}

function LanguageSwitcher({ locale, light }: { locale: Locale; light: boolean }) {
  const pathname = usePathname();
  const router = useRouter();

  return (
    <label className="relative flex items-center">
      <Globe2
        aria-hidden="true"
        className={`pointer-events-none absolute start-3 size-4 ${light ? 'text-[#555]' : 'text-slate-300'}`}
      />
      <span className="sr-only">Language</span>
      <select
        className={`h-10 appearance-none rounded-xl border pe-8 ps-9 text-sm font-semibold outline-none ${
          light
            ? 'border-[#ece5df] bg-white text-[#303030] shadow-sm focus:border-[#ff4f16]'
            : 'border-white/10 bg-slate-900 text-slate-100 focus:border-cyan-400'
        }`}
        onChange={(event) => {
          const segments = pathname.split('/');
          segments[1] = event.target.value;
          router.replace(segments.join('/'));
        }}
        value={locale}
      >
        {supportedLocales.map((supportedLocale) => (
          <option key={supportedLocale} value={supportedLocale}>
            {supportedLocale.toUpperCase()}
          </option>
        ))}
      </select>
    </label>
  );
}

function readOrganizationName(value: unknown): string | null {
  return typeof value === 'string' && value.trim() ? value : null;
}
