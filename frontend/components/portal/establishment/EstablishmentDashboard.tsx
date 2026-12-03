import { Clock3, ShoppingBasket, Store, Truck } from 'lucide-react';

import { type Locale } from '@/lib/locales';
import { SupplierPage, SupplierPageHero } from '@/components/portal/supplier/SupplierPageLayout';

const copy = {
  fr: {
    heroTitle: 'Bienvenue dans votre espace établissement',
    heroBody: 'Découvrez bientôt des fournisseurs, centralisez vos achats et suivez vos commandes depuis un seul espace.',
    comingSoon: 'Bientôt disponible',
    emptyTitle: 'Votre marketplace prendra vie ici',
    emptyBody: 'Nous préparons votre espace d’achat professionnel. Vous pourrez parcourir les catalogues, comparer les offres et commander auprès de vos fournisseurs.',
    discover: 'Découvrir les fournisseurs',
    order: 'Centraliser les commandes',
    delivery: 'Suivre les livraisons',
  },
  en: {
    heroTitle: 'Welcome to your establishment workspace',
    heroBody: 'Soon you will be able to discover suppliers, centralize purchasing, and track every order from one workspace.',
    comingSoon: 'Coming soon',
    emptyTitle: 'Your marketplace will come to life here',
    emptyBody: 'We are preparing your professional purchasing workspace. You will be able to browse catalogues, compare offers, and order from your suppliers.',
    discover: 'Discover suppliers',
    order: 'Centralize orders',
    delivery: 'Track deliveries',
  },
  ar: {
    heroTitle: 'مرحباً بك في مساحة مؤسستك',
    heroBody: 'ستتمكن قريباً من اكتشاف الموردين وتنظيم مشترياتك وتتبع جميع طلباتك من مساحة واحدة.',
    comingSoon: 'قريباً',
    emptyTitle: 'سيظهر سوقك هنا',
    emptyBody: 'نقوم بإعداد مساحة المشتريات المهنية الخاصة بك لتصفح الكتالوجات ومقارنة العروض والطلب من الموردين.',
    discover: 'اكتشاف الموردين',
    order: 'تنظيم الطلبات',
    delivery: 'تتبع عمليات التسليم',
  },
} satisfies Record<Locale, Record<string, string>>;

export function EstablishmentDashboard({ locale }: { locale: Locale }) {
  const t = copy[locale];

  return (
    <SupplierPage>
      <SupplierPageHero
        description={t.heroBody}
        illustrationClassName="scale-[0.98]"
        illustrationSrc="/images/establishment-dashboard.png"
        orange
        title={t.heroTitle}
      />

      <section className="relative isolate mt-7 min-h-[315px] overflow-hidden rounded-[20px] border border-[#eee7e1] bg-white px-6 py-9 shadow-[0_10px_30px_rgba(54,37,27,0.055)] sm:px-10 lg:px-12">
        <div className="pointer-events-none absolute -end-20 -top-28 size-[360px] rounded-full bg-[#fff1e9]" />
        <div className="relative z-10 max-w-[650px]">
          <span className="inline-flex items-center gap-2 rounded-full bg-[#ffe9de] px-3 py-1.5 text-xs font-extrabold uppercase tracking-[0.12em] text-[#ef511a]"><Clock3 className="size-3.5" />{t.comingSoon}</span>
          <h2 className="mt-5 text-[27px] font-extrabold tracking-[-0.035em] text-[#252321] sm:text-[32px]">{t.emptyTitle}</h2>
          <p className="mt-3 max-w-[590px] text-[15px] leading-6 text-[#716a66]">{t.emptyBody}</p>
          <div className="mt-7 grid gap-3 sm:grid-cols-3">
            <Feature icon={<Store className="size-5" />} label={t.discover} />
            <Feature icon={<ShoppingBasket className="size-5" />} label={t.order} />
            <Feature icon={<Truck className="size-5" />} label={t.delivery} />
          </div>
        </div>
      </section>
    </SupplierPage>
  );
}

function Feature({ icon, label }: { icon: React.ReactNode; label: string }) {
  return <div className="flex items-center gap-3 rounded-xl border border-[#f0e4dd] bg-[#fffaf7] px-4 py-3 text-sm font-bold text-[#4f4945]"><span className="grid size-9 shrink-0 place-items-center rounded-lg bg-[#ffe6d9] text-[#f0521b]">{icon}</span>{label}</div>;
}
