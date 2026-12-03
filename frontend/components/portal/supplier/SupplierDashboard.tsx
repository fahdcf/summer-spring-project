import { ClipboardList, Package } from "lucide-react";
import Link from "next/link";

import { getLocalizedPath, type Locale } from "@/lib/i18n";
import { SupplierPage, SupplierPageHero } from "@/components/portal/supplier/SupplierPageLayout";

const copy = {
  fr: { title: "Bienvenue dans votre espace fournisseur", body: "Publiez vos produits et traitez les commandes de vos clients.",
    catalog: "Gérer votre catalogue", orders: "Voir les commandes reçues" },
  en: { title: "Welcome to your supplier workspace", body: "Publish your products and fulfill your customers’ orders.",
    catalog: "Manage your catalogue", orders: "View incoming orders" },
  ar: { title: "مرحباً بك في مساحة المورد الخاصة بك", body: "انشر منتجاتك وعالج طلبات عملائك.",
    catalog: "إدارة الكتالوج", orders: "عرض الطلبات الواردة" },
} satisfies Record<Locale, Record<string, string>>;

export function SupplierDashboard({ locale }: { locale: Locale }) {
  const t = copy[locale];
  const links = [
    { label: t.catalog, path: "/supplier/catalogue", Icon: Package },
    { label: t.orders, path: "/supplier/orders", Icon: ClipboardList },
  ];
  return (
    <SupplierPage>
      <SupplierPageHero description={t.body} illustrationSrc="/images/supplier-dashboard-hero-v2.png" orange title={t.title} />
      <div className="mt-6 grid gap-4 sm:grid-cols-2">
        {links.map(({ label, path, Icon }) => (
          <Link key={path} href={getLocalizedPath(locale, path)}
            className="flex items-center gap-3 rounded-xl border border-[#eee7e1] bg-white p-5 font-bold text-[#a43b15] hover:bg-[#fff1e9]">
            <Icon className="size-5" />{label}
          </Link>
        ))}
      </div>
    </SupplierPage>
  );
}
