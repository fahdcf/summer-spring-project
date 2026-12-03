import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { describe, it, expect, vi, beforeEach } from 'vitest';
import { ProductForm } from './ProductForm';
import * as productsApi from '@/src/redux/api/productApi';

const mockPush = vi.fn();
const mockRefresh = vi.fn();

vi.mock('next/navigation', () => ({
  useRouter: () => ({
    push: mockPush,
    refresh: mockRefresh,
  }),
}));

vi.mock('@/src/redux/api/productApi', async () => {
  const actual = await vi.importActual<typeof import('@/src/redux/api/productApi')>('@/src/redux/api/productApi');
  return {
    ...actual,
    useCreateProductMutation: vi.fn(),
    useUpdateProductMutation: vi.fn(),
    useUploadProductImageMutation: vi.fn(),
  };
});

// Typed mock for CategoryMultiSelect
vi.mock('@/components/catalogue/CategoryMultiSelect', () => ({
  CategoryMultiSelect: ({
    onChange,
    errorMessage,
  }: {
    onChange: (value: string[]) => void;
    errorMessage?: string;
  }) => (
    <div>
      <button
        type="button"
        data-testid="select-category-btn"
        onClick={() => onChange(['123e4567-e89b-12d3-a456-426614174000'])}
      >
        Select Category
      </button>
      {errorMessage && <span role="alert">{errorMessage}</span>}
    </div>
  ),
}));

describe('ProductForm', () => {
  const mockCreateProduct = vi.fn();
  const mockUpdateProduct = vi.fn();
  const mockUploadProductImage = vi.fn();

  beforeEach(() => {
    vi.clearAllMocks();

    vi.mocked(productsApi.useCreateProductMutation).mockReturnValue([
      mockCreateProduct,
      { isLoading: false },
    ] as unknown as ReturnType<typeof productsApi.useCreateProductMutation>);

    vi.mocked(productsApi.useUpdateProductMutation).mockReturnValue([
      mockUpdateProduct,
      { isLoading: false },
    ] as unknown as ReturnType<typeof productsApi.useUpdateProductMutation>);

    vi.mocked(productsApi.useUploadProductImageMutation).mockReturnValue([
      mockUploadProductImage,
      { isLoading: false },
    ] as unknown as ReturnType<typeof productsApi.useUploadProductImageMutation>);
  });

  it('validates missing titles and category selection on submission', async () => {
    const user = userEvent.setup();
    render(<ProductForm locale="fr" mode="create" />);

    // Click submit without entering required titles or selecting a category
    await user.click(screen.getByRole('button', { name: 'Créer le produit' }));

    await waitFor(() => {
      const errorMessages = screen.getAllByText('Title is required');
      expect(errorMessages.length).toBe(3); // French, Arabic, and English
      expect(screen.getByText('Select at least one category')).toBeInTheDocument();
    });

    expect(mockCreateProduct).not.toHaveBeenCalled();
  });

  it('validates negative price values', async () => {
    const user = userEvent.setup();
    render(<ProductForm locale="fr" mode="create" />);

    // Enter negative price
    const priceInput = screen.getByLabelText('Prix de base');
    await user.clear(priceInput);
    await user.type(priceInput, '-10');

    await user.click(screen.getByRole('button', { name: 'Créer le produit' }));

    await waitFor(() => {
      expect(screen.getByText('Price must be greater than or equal to zero')).toBeInTheDocument();
    });

    expect(mockCreateProduct).not.toHaveBeenCalled();
  });

  it('submits successfully with valid data in all three languages', async () => {
    const user = userEvent.setup();
    const mockUnwrap = vi.fn().mockResolvedValue({ id: 'prod-999' });
    mockCreateProduct.mockReturnValue({ unwrap: mockUnwrap });

    render(<ProductForm locale="fr" mode="create" />);

    // Fill titles in French, Arabic, and English
    await user.type(screen.getByPlaceholderText('Tomates cerises'), 'Tomates Bio');
    await user.type(screen.getByPlaceholderText('طماطم كرزية'), 'طماطم عضوية');
    await user.type(screen.getByPlaceholderText('Cherry tomatoes'), 'Organic Tomatoes');

    // Fill base price
    const priceInput = screen.getByLabelText('Prix de base');
    await user.clear(priceInput);
    await user.type(priceInput, '25.5');

    // Select Category
    await user.click(screen.getByTestId('select-category-btn'));

    // Submit form
    await user.click(screen.getByRole('button', { name: 'Créer le produit' }));

    await waitFor(() => {
      expect(mockCreateProduct).toHaveBeenCalledWith({
        translations: {
          fr: { title: 'Tomates Bio', description: null },
          ar: { title: 'طماطم عضوية', description: null },
          en: { title: 'Organic Tomatoes', description: null },
        },
        sku: null,
        basePrice: 25.5,
        currency: 'MAD',
        unit: 'PIECE',
        publicationStatus: 'DRAFT',
        active: true,
        categoryIds: ['123e4567-e89b-12d3-a456-426614174000'],
      });
    });

    expect(mockPush).toHaveBeenCalledWith('/fr/supplier/catalogue');
    expect(mockRefresh).toHaveBeenCalled();
  });
});
