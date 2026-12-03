"use client";

import { useEffect, useId, useMemo, useRef, useState } from "react";
import { useLocale } from "next-intl";
import { AlertCircle, Check, ChevronDown, Loader2, X } from "lucide-react";

import { Button } from "@/components/ui/button";
import { buildCategoryTree, type CategoryTreeNode } from "@/lib/categoryTree";
import { defaultLocale, isLocale } from "@/lib/i18n";
import { cn } from "@/lib/utils";
import { type CategoryLocale, useCategoryOptionsQuery } from "@/src/redux/api/categoryApi";

type CategoryMultiSelectProps = {
  value: string[];
  onChange: (value: string[]) => void;
  locale?: CategoryLocale;
  disabled?: boolean;
  className?: string;
  placeholder?: string;
  errorMessage?: string;
  label?: string;
  triggerClassName?: string;
};

export function CategoryMultiSelect({
  value,
  onChange,
  locale,
  disabled = false,
  className,
  placeholder = "Select categories",
  errorMessage,
  label,
  triggerClassName,
}: CategoryMultiSelectProps) {
  const nextLocale = useLocale();
  const activeLocale: CategoryLocale =
    locale ?? (isLocale(nextLocale) ? nextLocale : defaultLocale);
  const { options, isLoading, isFetching, isError, error, refetch } =
    useCategoryOptionsQuery(activeLocale);
  const [open, setOpen] = useState(false);

  // Compute expanded categories directly from options
  const defaultExpandedCategories = useMemo(() => {
    const newExpanded = new Set<string>();
    if (options.length > 0) {
      const categories = options.map((option) => option.category);
      const tree = buildCategoryTree(categories);

      // Expand only top-level parent categories (those with children and no parent)
      tree.forEach(node => {
        if (node.children.length > 0) {
          newExpanded.add(node.id);
        }
      });
    }
    return newExpanded;
  }, [options]);

  const [userExpandedCategories, setUserExpandedCategories] = useState<Set<string>>(new Set());

  // Merge default expanded categories with user toggled categories
  const expandedCategories = useMemo(() => {
    // If user has manually toggled categories, use those instead of defaults
    if (userExpandedCategories.size > 0) {
      return userExpandedCategories;
    }
    return defaultExpandedCategories;
  }, [defaultExpandedCategories, userExpandedCategories]);
  const panelRef = useRef<HTMLDivElement>(null);
  const triggerId = useId();
  const listboxId = useId();
  const loading = isLoading || isFetching;

  useEffect(() => {
    function handlePointerDown(event: MouseEvent) {
      if (
        open &&
        panelRef.current &&
        !panelRef.current.contains(event.target as Node)
      ) {
        setOpen(false);
      }
    }

    function handleEscape(event: KeyboardEvent) {
      if (event.key === "Escape") {
        setOpen(false);
      }
    }

    document.addEventListener("mousedown", handlePointerDown);
    document.addEventListener("keydown", handleEscape);

    return () => {
      document.removeEventListener("mousedown", handlePointerDown);
      document.removeEventListener("keydown", handleEscape);
    };
  }, [open]);

  const selectedOptions = useMemo(
    () => options.filter((option) => value.includes(option.value)),
    [options, value],
  );

  const selectedLabels = selectedOptions.map((option) => option.label);
  const hasSelection = selectedLabels.length > 0;
  const queryErrorMessage = isError
    ? getQueryErrorMessage(error)
    : null;
  const visibleError = errorMessage ?? queryErrorMessage;

   // Build hierarchical tree from flat category list
   const categoryTree = useMemo(() => {
     const categories = options.map((option) => option.category);
     return buildCategoryTree(categories);
   }, [options]);

  function toggleCategory(categoryId: string) {
    if (disabled) {
      return;
    }

    const next = value.includes(categoryId)
      ? value.filter((selectedId) => selectedId !== categoryId)
      : [...value, categoryId];

    onChange(next);
  }

  function toggleExpandCategory(categoryId: string) {
    const newExpanded = new Set(userExpandedCategories);
    if (newExpanded.has(categoryId)) {
      newExpanded.delete(categoryId);
    } else {
      newExpanded.add(categoryId);
    }
    setUserExpandedCategories(newExpanded);
  }

  function clearSelection() {
    if (!disabled) {
      onChange([]);
    }
  }

  return (
    <div className={cn("space-y-2", className)} ref={panelRef}>
      {label ? (
        <span className="text-sm font-medium text-foreground">{label}</span>
      ) : null}

      <div className="relative">
        <Button
          aria-expanded={open}
          aria-controls={listboxId}
          aria-haspopup="listbox"
          className={cn(
            "h-auto min-h-10 w-full justify-between gap-2 px-3 py-2 pe-20 text-start",
            "rounded-xl border-[#e7ddd7] bg-[#fffdfb] text-[#342f2c] hover:bg-[#fff8f3]",
            open && "border-[#ff4f16] ring-3 ring-[#ff4f16]/10",
            triggerClassName,
          )}
          disabled={disabled}
          id={triggerId}
          onClick={() => setOpen((current) => !current)}
          type="button"
          variant="outline"
        >
          <span className="flex min-w-0 flex-1 flex-wrap gap-1.5">
            {hasSelection ? (
              selectedOptions.slice(0, 3).map((item) => (
                <span
                  className="inline-flex max-w-full items-center gap-1 rounded-full bg-muted px-2 py-1 text-xs text-foreground"
                  key={item.value}
                >
                  <span className="max-w-[12rem] truncate">{item.label}</span>
                </span>
              ))
            ) : (
              <span className="text-sm text-muted-foreground">
                {placeholder}
              </span>
            )}

            {selectedLabels.length > 3 ? (
              <span className="inline-flex items-center rounded-full bg-muted px-2 py-1 text-xs text-muted-foreground">
                +{selectedLabels.length - 3}
              </span>
            ) : null}
          </span>

          <span className="flex items-center gap-1">
            <ChevronDown
              className={cn(
                "size-4 text-muted-foreground transition-transform",
                open && "rotate-180",
              )}
            />
          </span>
        </Button>

        {hasSelection ? (
          <button
            aria-label="Clear selection"
            className="absolute inset-y-0 end-10 flex items-center justify-center rounded-md px-2 text-muted-foreground transition-colors hover:text-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring/50"
            disabled={disabled}
            onClick={(event) => {
              event.preventDefault();
              event.stopPropagation();
              clearSelection();
            }}
            type="button"
          >
            <X className="size-4" />
          </button>
        ) : null}

        {open ? (
          <div
            aria-labelledby={triggerId}
            className="absolute z-30 mt-2 w-full overflow-hidden rounded-xl border border-border bg-background shadow-lg shadow-black/5"
            id={listboxId}
            role="listbox"
            aria-multiselectable="true"
          >
            <div className="flex items-center justify-between gap-2 border-b border-border px-3 py-2">
              <div className="min-w-0">
                <p className="text-sm font-bold text-[#342f2c]">
                  Categories
                </p>
                <p className="text-xs text-muted-foreground">
                  {selectedLabels.length
                    ? `${selectedLabels.length} selected`
                    : "Choose one or more categories"}
                </p>
              </div>
              <Button
                className="shrink-0"
                disabled={!hasSelection || disabled}
                onClick={clearSelection}
                size="sm"
                type="button"
                variant="ghost"
              >
                Clear
              </Button>
            </div>

            <div className="max-h-72 overflow-auto p-2">
              {loading ? (
                <StateRow
                  description="Fetching categories from the API"
                  icon={<Loader2 className="size-4 animate-spin" />}
                  title="Loading categories"
                />
              ) : queryErrorMessage ? (
                <StateRow
                  description={queryErrorMessage}
                  icon={<AlertCircle className="size-4" />}
                  title="Unable to load categories"
                  action={
                    <Button
                      onClick={() => refetch()}
                      size="sm"
                      type="button"
                      variant="outline"
                    >
                      Retry
                    </Button>
                  }
                />
              ) : options.length === 0 ? (
                <StateRow
                  description="No categories are available yet"
                  icon={<AlertCircle className="size-4" />}
                  title="Empty catalogue"
                />
              ) : (
                <CategoryTreeList
                  activeLocale={activeLocale}
                  disabled={disabled}
                  expandedCategories={expandedCategories}
                  nodes={categoryTree}
                  onExpand={toggleExpandCategory}
                  onToggle={toggleCategory}
                  value={value}
                />
              )}
            </div>
          </div>
        ) : null}
      </div>

      {visibleError ? (
        <p className="text-sm text-destructive">{visibleError}</p>
      ) : hasSelection ? (
        <p className="text-xs text-muted-foreground">
          {selectedLabels.join(", ")}
        </p>
      ) : (
        <p className="text-xs text-muted-foreground">
          Categories will follow the active language, with French as fallback.
        </p>
      )}
    </div>
  );
}

type CategoryTreeListProps = {
  nodes: CategoryTreeNode[];
  value: string[];
  onToggle: (categoryId: string) => void;
  disabled?: boolean;
  level?: number;
  activeLocale: CategoryLocale;
  expandedCategories?: Set<string>;
  onExpand?: (categoryId: string) => void;
};

function CategoryTreeList({
  nodes,
  value,
  onToggle,
  disabled = false,
  level = 0,
  activeLocale,
  expandedCategories = new Set(),
  onExpand,
}: CategoryTreeListProps) {
  return (
    <>
      {nodes.map((node) => (
        <CategoryTreeItem
          key={node.id}
          activeLocale={activeLocale}
          expanded={expandedCategories.has(node.id)}
          expandedCategories={expandedCategories}
          level={level}
          node={node}
          onExpand={onExpand}
          onToggle={onToggle}
          value={value}
          disabled={disabled}
        />
      ))}
    </>
  );
}

type CategoryTreeItemProps = {
  node: CategoryTreeNode;
  value: string[];
  onToggle: (categoryId: string) => void;
  onExpand?: (categoryId: string) => void;
  disabled?: boolean;
  level: number;
  activeLocale: CategoryLocale;
  expanded?: boolean;
  expandedCategories?: Set<string>;
};

function CategoryTreeItem({
  node,
  value,
  onToggle,
  onExpand,
  disabled = false,
  level,
  activeLocale,
  expanded = false,
  expandedCategories = new Set(),
}: CategoryTreeItemProps) {
  const checked = value.includes(node.id);
  const hasChildren = node.children.length > 0;
  const nodeLabel = getNodeLabel(node, activeLocale);

  const handleExpandClick = (e: React.MouseEvent) => {
    e.stopPropagation();
    if (onExpand) {
      onExpand(node.id);
    }
  };

  return (
    <div className="space-y-1">
      <button
        aria-selected={checked}
        className={cn(
          "flex w-full items-start gap-3 rounded-lg px-3 py-2 text-start transition-colors",
          "text-[#4f4945] hover:bg-[#fff3ed] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#ff4f16]/30",
          checked && "bg-[#fff0e8]",
          !node.active && "opacity-60",
          level > 0 && "border-l-2 border-[#eee7e1] ms-2",
        )}
        disabled={disabled || !node.active}
        onClick={() => onToggle(node.id)}
        role="option"
        style={{ paddingInlineStart: `${level * 1.25 + 0.75}rem` }}
        type="button"
      >
        <span
          aria-hidden="true"
          className={cn(
            "mt-0.5 flex size-5 shrink-0 items-center justify-center rounded border",
            checked
              ? "border-primary bg-primary text-primary-foreground"
              : "border-border bg-background",
          )}
        >
          {checked ? <Check className="size-3.5" /> : null}
        </span>

        <span className="min-w-0 flex-1">
          <span className="flex items-center gap-2">
            {hasChildren ? (
              <button
                aria-label={expanded ? "Collapse subcategories" : "Expand subcategories"}
                className="flex size-4 shrink-0 items-center justify-center text-[#f0521b] hover:bg-[#fff0e8] rounded-sm"
                onClick={handleExpandClick}
                type="button"
              >
                <ChevronDown className={cn("size-3.5", expanded ? "rotate-0" : "-rotate-90", "transition-transform")} />
              </button>
            ) : null}
            <span className="block truncate text-sm font-medium text-foreground">
              {nodeLabel}
            </span>
          </span>
          {!node.active ? (
            <span className="mt-0.5 block text-xs text-muted-foreground">
              Inactive
            </span>
          ) : null}
        </span>
      </button>

      {hasChildren && expanded ? (
        <CategoryTreeList
          activeLocale={activeLocale}
          disabled={disabled}
          expandedCategories={expandedCategories}
          level={level + 1}
          nodes={node.children}
          onExpand={onExpand}
          onToggle={onToggle}
          value={value}
        />
      ) : null}
    </div>
  );
}

type StateRowProps = {
  title: string;
  description?: string;
  icon: React.ReactNode;
  action?: React.ReactNode;
};

function StateRow({ title, description, icon, action }: StateRowProps) {
  return (
    <div className="flex min-h-40 flex-col items-center justify-center gap-3 rounded-lg border border-dashed border-border px-4 py-6 text-center">
      <div className="flex size-10 items-center justify-center rounded-full bg-muted text-muted-foreground">
        {icon}
      </div>
      <div className="space-y-1">
        <p className="text-sm font-medium text-foreground">{title}</p>
        {description ? (
          <p className="max-w-sm text-sm text-muted-foreground">
            {description}
          </p>
        ) : null}
      </div>
      {action}
    </div>
  );
}

function getNodeLabel(node: CategoryTreeNode, locale: CategoryLocale) {
  switch (locale) {
    case "fr":
      return node.nameFr || node.nameEn;
    case "ar":
      return node.nameAr || node.nameFr || node.nameEn;
    case "en":
    default:
      return node.nameEn || node.nameFr;
  }
}

function getQueryErrorMessage(error: unknown) {
  if (!error || typeof error !== "object") {
    return "An unexpected error occurred while loading categories.";
  }

  const responseError = error as {
    status?: number;
    data?: { message?: string; code?: string };
    error?: string;
  };

  return (
    responseError.data?.message ??
    responseError.data?.code ??
    responseError.error ??
    "An unexpected error occurred while loading categories."
  );
}
