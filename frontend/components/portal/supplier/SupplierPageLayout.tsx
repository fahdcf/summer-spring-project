import Image from 'next/image';

import { cn } from '@/lib/utils';

export function SupplierPage({ children, className }: { children: React.ReactNode; className?: string }) {
  return <div className={cn('mx-auto w-full max-w-[1240px] space-y-7', className)}>{children}</div>;
}

export function SupplierPageHero({
  eyebrow,
  title,
  description,
  illustrationSrc,
  actions,
  orange = false,
  compact = false,
  illustrationClassName,
}: {
  eyebrow?: string;
  title: string;
  description: string;
  illustrationSrc: string;
  actions?: React.ReactNode;
  orange?: boolean;
  compact?: boolean;
  illustrationClassName?: string;
}) {
  return (
    <section className={cn(
      'relative isolate overflow-hidden rounded-[20px] px-6 shadow-[0_12px_34px_rgba(82,50,32,0.08)] sm:px-9',
      compact ? 'min-h-[190px] py-5 sm:py-5' : 'min-h-[292px] py-8 sm:py-10',
      orange ? 'bg-gradient-to-r from-[#ff4b0f] via-[#ff6928] to-[#ffd0b5] text-white' : 'border border-[#eee4dd] bg-[#fff8f3] text-[#24211f]',
    )}>
      <div className={cn('relative z-10 flex max-w-[535px] flex-col justify-center', compact ? 'min-h-[148px]' : 'min-h-[210px]')}>
        {eyebrow ? <p className={cn(compact ? 'mb-2' : 'mb-3', 'text-xs font-extrabold uppercase tracking-[0.18em]', orange ? 'text-white/80' : 'text-[#f15a24]')}>{eyebrow}</p> : null}
        <h1 className={cn('max-w-[500px] font-extrabold leading-[1.12] tracking-[-0.04em]', compact ? 'text-[29px] sm:text-[34px]' : 'text-[32px] sm:text-[40px]')}>{title}</h1>
        <p className={cn(compact ? 'mt-2' : 'mt-4', 'max-w-[500px] text-[15px] leading-6 sm:text-base', orange ? 'text-white/95' : 'text-[#6f6965]')}>{description}</p>
        {actions ? <div className={cn(compact ? 'mt-4' : 'mt-6', 'flex flex-wrap gap-3')}>{actions}</div> : null}
      </div>
      {orange ? <><div className="pointer-events-none absolute -top-[38%] end-[2%] z-0 hidden h-[145%] w-[45%] rounded-full bg-[#ffe4d2]/65 lg:block" /><div className="pointer-events-none absolute -bottom-[42%] start-[30%] z-0 hidden h-[72%] w-[76%] -rotate-6 rounded-[50%] bg-[#ffac7b]/55 lg:block" /></> : null}
      <div className={cn('pointer-events-none absolute inset-y-0 hidden lg:block', orange ? 'end-[1%] z-[1] w-[52%]' : 'end-[-7%] w-[55%]')}>
        <Image alt="" className={cn('object-contain object-center', illustrationClassName ?? (orange ? 'scale-[1.28]' : compact ? 'scale-[0.92]' : ''))} fill priority sizes="(max-width: 1024px) 0px, 55vw" src={illustrationSrc} />
      </div>
    </section>
  );
}

export function SupplierPanel({
  title,
  description,
  badge,
  children,
  className,
  overflowVisible = false,
}: {
  title?: string;
  description?: string;
  badge?: React.ReactNode;
  children: React.ReactNode;
  className?: string;
  overflowVisible?: boolean;
}) {
  return (
    <section className={cn(overflowVisible ? 'overflow-visible' : 'overflow-hidden', 'rounded-[20px] border border-[#eee7e1] bg-white shadow-[0_10px_30px_rgba(54,37,27,0.055)]', className)}>
      {title || description || badge ? (
        <header className="flex flex-col gap-3 border-b border-[#f0e9e4] px-5 py-5 sm:flex-row sm:items-center sm:justify-between sm:px-7">
          <div>
            {title ? <h2 className="text-xl font-extrabold tracking-[-0.025em] text-[#262321]">{title}</h2> : null}
            {description ? <p className="mt-1 text-sm text-[#77706c]">{description}</p> : null}
          </div>
          {badge ? <div className="shrink-0">{badge}</div> : null}
        </header>
      ) : null}
      <div className="p-5 sm:p-7">{children}</div>
    </section>
  );
}

export const supplierPrimaryButtonClass = 'inline-flex h-11 items-center justify-center gap-2 rounded-xl bg-[#ff4f16] px-5 text-sm font-bold text-white shadow-[0_8px_20px_rgba(255,79,22,0.2)] transition hover:bg-[#ed4610] hover:shadow-[0_10px_24px_rgba(255,79,22,0.26)]';
export const supplierSecondaryButtonClass = 'inline-flex h-11 items-center justify-center gap-2 rounded-xl border border-[#e8ddd6] bg-white px-5 text-sm font-bold text-[#4e4946] shadow-sm transition hover:border-[#f3b69e] hover:bg-[#fff8f4] hover:text-[#f0521b]';
