import { CategoryResponse } from '@/src/redux/api/categoryApi';

export interface CategoryTreeNode extends CategoryResponse {
  children: CategoryTreeNode[];
}

export function buildCategoryTree(categories: CategoryResponse[]): CategoryTreeNode[] {
  const map = new Map<string, CategoryTreeNode>();
  const roots: CategoryTreeNode[] = [];

  // Create all nodes first
  categories.forEach((cat) => {
    map.set(cat.id, { ...cat, children: [] });
  });

  // Build the tree structure
  map.forEach((node) => {
    if (node.parentId && map.has(node.parentId)) {
      map.get(node.parentId)!.children.push(node);
    } else {
      roots.push(node);
    }
  });

  // Sort children by sortOrder
  const sortChildren = (nodes: CategoryTreeNode[]): CategoryTreeNode[] => {
    return nodes
      .map(node => ({
        ...node,
        children: sortChildren(node.children)
      }))
      .sort((a, b) => a.sortOrder - b.sortOrder);
  };

  return sortChildren(roots);
}
