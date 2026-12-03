-- =============================================================================
-- V006__seed_root_categories.sql
-- B2B VISTA
-- Seed initial root categories for B2B food marketplace
-- =============================================================================

-- =============================================================================
-- Root categories (parent_id = NULL)
-- These are the top-level categories for the B2B food marketplace.
-- Each category has translations in French, Arabic, and English.
-- =============================================================================

INSERT INTO categories (name_fr, name_ar, name_en, slug, description_fr, description_ar, description_en, sort_order, is_active, is_deleted)
VALUES
    (
        'Fruits et Légumes',
        'فواكه وخضروات',
        'Fruits & Vegetables',
        'fruits-vegetables',
        'Frais et produits du terroir',
        'طازج ومنتجات محلية',
        'Fresh and local produce',
        1,
        TRUE,
        FALSE
    ),
    (
        'Viandes et Volailles',
        'لحوم ودواجن',
        'Meat & Poultry',
        'meat-poultry',
        'Viandes fraîches et volailles',
        'لحوم طازجة ودواجن',
        'Fresh meats and poultry',
        2,
        TRUE,
        FALSE
    ),
    (
        'Produits Laitiers',
        'منتجات ألبان',
        'Dairy',
        'dairy',
        'Produits laitiers et fromages',
        'منتجات ألبان وأجبان',
        'Dairy products and cheeses',
        3,
        TRUE,
        FALSE
    ),
    (
        'Boissons',
        'مشروبات',
        'Beverages',
        'beverages',
        'Boissons gazeuses et non gazeuses',
        'مشروبات غازية وغير غازية',
        'Carbonated and non-carbonated drinks',
        4,
        TRUE,
        FALSE
    ),
    (
        'Épicerie',
        'بقالة',
        'Grocery',
        'grocery',
        'Produits d''épicerie secs et en conserve',
        'منتجات بقالة جافة ومعلبة',
        'Dry and canned grocery products',
        5,
        TRUE,
        FALSE
    ),
    (
        'Surgelés',
        'مجمدات',
        'Frozen Foods',
        'frozen-foods',
        'Aliments surgelés et surgelés',
        'أطعمة مجمدة ومجمدات',
        'Frozen and frozen foods',
        6,
        TRUE,
        FALSE
    ),
    (
        'Boulangerie',
        'مخبوزات',
        'Bakery',
        'bakery',
        'Produits de boulangerie et pâtisserie',
        'منتجات المخابز والحلويات',
        'Bakery and pastry products',
        7,
        TRUE,
        FALSE
    ),
    (
        'Hygiène',
        'نظافة',
        'Hygiene',
        'hygiene',
        'Produits d''hygiène et de nettoyage',
        'منتجات النظافة والتنظيف',
        'Hygiene and cleaning products',
        8,
        TRUE,
        FALSE
    )
ON CONFLICT (slug) DO NOTHING;