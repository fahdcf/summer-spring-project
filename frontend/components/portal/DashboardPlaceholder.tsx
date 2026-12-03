type DashboardPlaceholderProps = {
  title: string;
  description: string;
  sectionLabel: string;
  comingSoonLabel: string;
};

export function DashboardPlaceholder({
  title,
  description,
  sectionLabel,
  comingSoonLabel,
}: DashboardPlaceholderProps) {
  return (
    <section className="max-w-3xl">
      <p className="text-sm font-medium uppercase tracking-[0.2em] text-cyan-400">B2B VISTA</p>
      <h1 className="mt-3 text-3xl font-semibold text-white">{title}</h1>
      <p className="mt-2 text-slate-400">{description}</p>

      <div className="mt-8 rounded-xl border border-dashed border-white/15 bg-white/5 p-6">
        <p className="font-medium text-slate-200">{sectionLabel}</p>
        <p className="mt-1 text-sm text-slate-400">{comingSoonLabel}</p>
      </div>
    </section>
  );
}
