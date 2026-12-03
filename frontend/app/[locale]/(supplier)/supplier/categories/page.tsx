'use client';

import { useState } from 'react';
import { useLocale } from 'next-intl';
import {
  useGetCategoriesQuery,
  useDeleteCategoryMutation,
  useCreateCategoryMutation,
  useUpdateCategoryMutation
} from '@/src/redux/api/categoryApi';
import { buildCategoryTree, CategoryTreeNode } from '@/lib/categoryTree';
import { FolderTree, Plus, Trash2, X, AlertTriangle, Pencil } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { SupplierPage, SupplierPageHero, SupplierPanel, supplierPrimaryButtonClass, supplierSecondaryButtonClass } from '@/components/portal/supplier/SupplierPageLayout';
import { isLocale } from '@/lib/locales';

export default function SupplierCategoriesPage() {
  const nextLocale = useLocale();
  const locale = isLocale(nextLocale) ? nextLocale : 'fr';
  const text = copy[locale];
  const { data: categories = [], isLoading } = useGetCategoriesQuery();
  const [deleteCategory, { isLoading: isDeleting }] = useDeleteCategoryMutation();
  const [createCategory, { isLoading: isCreating }] = useCreateCategoryMutation();
  const [updateCategory, { isLoading: isUpdating }] = useUpdateCategoryMutation();

  const [isModalOpen, setIsModalOpen] = useState(false);
  const [isEditModalOpen, setIsEditModalOpen] = useState(false);
  const [selectedParentId, setSelectedParentId] = useState<string | null>(null);
  const [selectedCategory, setSelectedCategory] = useState<CategoryTreeNode | null>(null);

  // Custom Delete Modal State
  const [categoryToDelete, setCategoryToDelete] = useState<{ id: string; name: string } | null>(null);

  const [formData, setFormData] = useState({
    nameEn: '',
    nameFr: '',
    nameAr: '',
    slug: '',
  });

  const tree = buildCategoryTree(categories);

  const handleOpenAddModal = (parentId: string | null = null) => {
    setSelectedParentId(parentId);
    setFormData({ nameEn: '', nameFr: '', nameAr: '', slug: '' });
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (category: CategoryTreeNode) => {
    setSelectedCategory(category);
    setFormData({
      nameEn: category.nameEn,
      nameFr: category.nameFr,
      nameAr: category.nameAr,
      slug: category.slug,
    });
    setIsEditModalOpen(true);
  };

  const handleCreateCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    const generatedSlug = (formData.slug || formData.nameEn)
      .toLowerCase()
      .trim()
      .replace(/[^a-z0-9\s-]/g, '')
      .replace(/\s+/g, '-');

    try {
      await createCategory({
        parentId: selectedParentId,
        nameEn: formData.nameEn,
        nameFr: formData.nameFr || formData.nameEn,
        nameAr: formData.nameAr || formData.nameEn,
        slug: generatedSlug,
        sortOrder: 0,
      }).unwrap();

      setIsModalOpen(false);
    } catch (err) {
      console.error('Failed to create category:', err);
    }
  };

  const handleUpdateCategory = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCategory) return;

    const generatedSlug = (formData.slug || formData.nameEn)
      .toLowerCase()
      .trim()
      .replace(/[^a-z0-9\s-]/g, '')
      .replace(/\s+/g, '-');

    try {
      await updateCategory({
        categoryId: selectedCategory.id,
        body: {
          nameEn: formData.nameEn,
          nameFr: formData.nameFr || formData.nameEn,
          nameAr: formData.nameAr || formData.nameEn,
          slug: generatedSlug,
          sortOrder: selectedCategory.sortOrder,
          active: selectedCategory.active,
        }
      }).unwrap();

      setIsEditModalOpen(false);
    } catch (err) {
      console.error('Failed to update category:', err);
    }
  };

  const handleOpenDeleteModal = (id: string, name: string) => {
    setCategoryToDelete({ id, name });
  };

  const handleConfirmDelete = async () => {
    if (!categoryToDelete) return;

    try {
      await deleteCategory(categoryToDelete.id).unwrap();
      setCategoryToDelete(null);
    } catch (err) {
      console.error('Failed to delete category:', err);
    }
  };

  if (isLoading) {
    return <SupplierPage><div className="grid min-h-96 place-items-center rounded-[20px] border border-[#eee7e1] bg-white text-sm font-semibold text-[#7b746f]">{text.loading}</div></SupplierPage>;
  }

  return (
    <SupplierPage>
      <SupplierPageHero
        actions={<button className={supplierPrimaryButtonClass} onClick={() => handleOpenAddModal(null)} type="button"><Plus className="size-4" />{text.addRoot}</button>}
        compact
        description={text.description}
        eyebrow={text.eyebrow}
        illustrationSrc="/images/supplier-categories-hero-transparent.png"
        title={text.title}
      />

      <SupplierPanel badge={<span className="rounded-full bg-[#fff0e8] px-3 py-1.5 text-xs font-extrabold text-[#f0521b]">{categories.length} {text.categories}</span>} description={text.panelDescription} title={text.panelTitle}>
        {tree.length === 0 ? (
          <div className="grid min-h-56 place-items-center rounded-2xl border border-dashed border-[#eadbd2] bg-[#fffaf6] p-8 text-center text-sm text-[#77706c]">{text.empty}</div>
        ) : (
          tree.map((node) => (
            <CategoryRow
              key={node.id}
              node={node}
              level={0}
              onAddSubcategory={(id) => handleOpenAddModal(id)}
              onEdit={handleOpenEditModal}
              onDelete={handleOpenDeleteModal}
              labels={{ system: text.system, custom: text.custom }}
            />
          ))
        )}
      </SupplierPanel>

      {/* Edit Category Modal */}
      {isEditModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#28180f]/45 px-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-[20px] border border-[#eee4dd] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between pb-4">
              <h3 className="text-lg font-extrabold text-[#292522]">
                {text.editCategory}
              </h3>
              <button
                onClick={() => setIsEditModalOpen(false)}
                className="text-[#8c847f] hover:text-[#f0521b]"
              >
                <X className="size-5" />
              </button>
            </div>

            <form onSubmit={handleUpdateCategory} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-[#5f5955]">{text.nameEnglish}</label>
                <input
                  type="text"
                  required
                  value={formData.nameEn}
                  onChange={(e) => setFormData({ ...formData, nameEn: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 py-2.5 text-sm text-[#292522] focus:border-[#ff4f16] focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5f5955]">Slug</label>
                <input
                  type="text"
                  placeholder="auto-generated-if-empty"
                  value={formData.slug}
                  onChange={(e) => setFormData({ ...formData, slug: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 py-2.5 text-sm text-[#292522] focus:border-[#ff4f16] focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-3 pt-4">
                <Button
                  type="button"
                  variant="ghost"
                  onClick={() => setIsEditModalOpen(false)}
                  className={supplierSecondaryButtonClass}
                >
                  {text.cancel}
                </Button>
                <Button
                  type="submit"
                  disabled={isUpdating}
                  className={supplierPrimaryButtonClass}
                >
                  {isUpdating ? text.updating : text.update}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Add Category Modal */}
      {isModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#28180f]/45 px-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-[20px] border border-[#eee4dd] bg-white p-6 shadow-2xl">
            <div className="flex items-center justify-between pb-4">
              <h3 className="text-lg font-extrabold text-[#292522]">
                {selectedParentId ? text.addSubcategory : text.addCategory}
              </h3>
              <button
                onClick={() => setIsModalOpen(false)}
                className="text-[#8c847f] hover:text-[#f0521b]"
              >
                <X className="size-5" />
              </button>
            </div>

            <form onSubmit={handleCreateCategory} className="space-y-4">
              <div>
                <label className="block text-xs font-bold text-[#5f5955]">{text.nameEnglish}</label>
                <input
                  type="text"
                  required
                  value={formData.nameEn}
                  onChange={(e) => setFormData({ ...formData, nameEn: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 py-2.5 text-sm text-[#292522] focus:border-[#ff4f16] focus:outline-none"
                />
              </div>
              <div>
                <label className="block text-xs font-bold text-[#5f5955]">Slug</label>
                <input
                  type="text"
                  placeholder="auto-generated-if-empty"
                  value={formData.slug}
                  onChange={(e) => setFormData({ ...formData, slug: e.target.value })}
                  className="mt-1 w-full rounded-xl border border-[#e7ddd7] bg-[#fffdfb] px-3 py-2.5 text-sm text-[#292522] focus:border-[#ff4f16] focus:outline-none"
                />
              </div>

              <div className="flex justify-end gap-3 pt-4">
                <Button
                  type="button"
                  variant="ghost"
                  onClick={() => setIsModalOpen(false)}
                  className={supplierSecondaryButtonClass}
                >
                  {text.cancel}
                </Button>
                <Button
                  type="submit"
                  disabled={isCreating}
                  className={supplierPrimaryButtonClass}
                >
                  {isCreating ? text.creating : text.create}
                </Button>
              </div>
            </form>
          </div>
        </div>
      )}

      {/* Custom Delete Confirmation Modal */}
      {categoryToDelete && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#28180f]/45 px-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-[20px] border border-[#eee4dd] bg-white p-6 shadow-2xl">
            <div className="flex items-center gap-3 pb-2">
              <div className="flex size-10 items-center justify-center rounded-lg border border-rose-500/20 bg-rose-500/10 text-rose-400">
                <AlertTriangle className="size-5" />
              </div>
              <div>
                <h3 className="text-lg font-extrabold text-[#292522]">{text.deleteTitle}</h3>
                <p className="text-xs text-[#807873]">{text.deleteWarning}</p>
              </div>
            </div>

            <p className="py-4 text-sm text-[#625c58]">
              {text.deleteQuestion} <span className="font-bold text-[#292522]">&quot;{categoryToDelete.name}&quot;</span>?
            </p>

            <div className="flex justify-end gap-3 pt-2">
              <Button
                type="button"
                variant="ghost"
                disabled={isDeleting}
                onClick={() => setCategoryToDelete(null)}
                className={supplierSecondaryButtonClass}
              >
                {text.cancel}
              </Button>
              <Button
                type="button"
                disabled={isDeleting}
                onClick={handleConfirmDelete}
                className="bg-rose-500 text-white hover:bg-rose-600"
              >
                {isDeleting ? text.deleting : text.delete}
              </Button>
            </div>
          </div>
        </div>
      )}
    </SupplierPage>
  );
}

function CategoryRow({
  node,
  level,
  onAddSubcategory,
  onEdit,
  onDelete,
  labels,
}: {
  node: CategoryTreeNode;
  level: number;
  onAddSubcategory: (parentId: string) => void;
  onEdit: (category: CategoryTreeNode) => void;
  onDelete: (id: string, name: string) => void;
  labels: { system: string; custom: string };
}) {
  const isGlobalCategory = !node.organizationId;
  const hasSubcategories = node.children.length > 0;

  return (
    <div className="space-y-1">
      <div
        className="flex items-center justify-between rounded-xl border border-transparent p-3 transition-colors hover:border-[#f2e5de] hover:bg-[#fff9f5]"
        style={{ paddingInlineStart: `${level * 1.5 + 0.75}rem` }}
      >
        <div className="flex items-center gap-3">
          <FolderTree className="size-4 text-[#f0521b]" />
          <span className="font-bold text-[#36312e]">{node.nameEn}</span>
          <span className="text-xs text-[#99918c]">({node.slug})</span>
          {isGlobalCategory ? (
            <span className="rounded-full bg-[#f3f0ee] px-2 py-0.5 text-[10px] font-bold text-[#77706c]">{labels.system}</span>
          ) : (
            <span className="rounded-full border border-[#ffd4c1] bg-[#fff0e8] px-2 py-0.5 text-[10px] font-bold text-[#e95019]">{labels.custom}</span>
          )}
        </div>
        <div className="flex items-center gap-2">
          <Button
            size="icon"
            variant="ghost"
            className="text-[#817975] hover:bg-[#fff0e8] hover:text-[#f0521b]"
            onClick={() => onAddSubcategory(node.id)}
            title="Add subcategory"
          >
            <Plus className="size-4" />
          </Button>

          {/* Render edit button only for custom categories */}
          {!isGlobalCategory && (
            <Button
              size="icon"
              variant="ghost"
              className="text-[#817975] hover:bg-[#fff0e8] hover:text-[#f0521b]"
              onClick={() => onEdit(node)}
              title="Edit custom category"
            >
              <Pencil className="size-4" />
            </Button>
          )}

          {/* Render delete button only for custom categories */}
          {!isGlobalCategory && (
            <Button
              size="icon"
              variant="ghost"
              disabled={hasSubcategories}
              className={
                hasSubcategories
                  ? 'cursor-not-allowed text-slate-500 opacity-30'
                  : 'text-rose-400 hover:bg-rose-500/10 hover:text-rose-300'
              }
              onClick={() => onDelete(node.id, node.nameEn)}
              title={
                hasSubcategories
                  ? 'Delete subcategories before removing this category'
                  : 'Delete custom category'
              }
            >
              <Trash2 className="size-4" />
            </Button>
          )}
        </div>
      </div>
      {node.children.map((child) => (
        <CategoryRow
          key={child.id}
          node={child}
          level={level + 1}
          onAddSubcategory={onAddSubcategory}
          onEdit={onEdit}
          onDelete={onDelete}
          labels={labels}
        />
      ))}
    </div>
  );
}

const copy = {
  fr: { eyebrow: 'Organisation du catalogue', title: 'Hiérarchie des catégories', description: 'Structurez votre offre pour aider vos clients à trouver rapidement les bons produits.', addRoot: 'Ajouter une catégorie', categories: 'catégories', panelTitle: 'Arborescence du catalogue', panelDescription: 'Consultez les catégories globales et gérez vos sous-catégories personnalisées.', empty: 'Aucune catégorie trouvée.', loading: 'Chargement des catégories…', system: 'Système', custom: 'Personnalisée', addSubcategory: 'Ajouter une sous-catégorie', addCategory: 'Ajouter une catégorie personnalisée', nameEnglish: 'Nom de la catégorie (anglais)', cancel: 'Annuler', creating: 'Création…', create: 'Créer la catégorie', editCategory: 'Modifier la catégorie', updating: 'Mise à jour…', update: 'Mettre à jour', deleteTitle: 'Supprimer la catégorie', deleteWarning: 'Cette action est irréversible.', deleteQuestion: 'Voulez-vous vraiment supprimer', deleting: 'Suppression…', delete: 'Supprimer' },
  en: { eyebrow: 'Catalogue organization', title: 'Category hierarchy', description: 'Structure your offer so customers can quickly find the right products.', addRoot: 'Add a category', categories: 'categories', panelTitle: 'Catalogue tree', panelDescription: 'View global categories and manage your custom subcategories.', empty: 'No categories found.', loading: 'Loading categories…', system: 'System', custom: 'Custom', addSubcategory: 'Add subcategory', addCategory: 'Add custom category', nameEnglish: 'Category name (English)', cancel: 'Cancel', creating: 'Creating…', create: 'Create category', editCategory: 'Edit category', updating: 'Updating…', update: 'Update category', deleteTitle: 'Delete category', deleteWarning: 'This action cannot be undone.', deleteQuestion: 'Are you sure you want to delete', deleting: 'Deleting…', delete: 'Delete' },
  ar: { eyebrow: 'تنظيم الكتالوج', title: 'تسلسل الفئات', description: 'نظّم عرضك لمساعدة العملاء على العثور بسرعة على المنتجات المناسبة.', addRoot: 'إضافة فئة', categories: 'فئات', panelTitle: 'شجرة الكتالوج', panelDescription: 'اعرض الفئات العامة وأدر الفئات الفرعية المخصصة.', empty: 'لم يتم العثور على فئات.', loading: 'جارٍ تحميل الفئات…', system: 'النظام', custom: 'مخصصة', addSubcategory: 'إضافة فئة فرعية', addCategory: 'إضافة فئة مخصصة', nameEnglish: 'اسم الفئة (بالإنجليزية)', cancel: 'إلغاء', creating: 'جارٍ الإنشاء…', create: 'إنشاء الفئة', editCategory: 'تعديل الفئة', updating: 'جارٍ التحديث…', update: 'تحديث الفئة', deleteTitle: 'حذف الفئة', deleteWarning: 'لا يمكن التراجع عن هذا الإجراء.', deleteQuestion: 'هل تريد بالتأكيد حذف', deleting: 'جارٍ الحذف…', delete: 'حذف' },
} as const;
