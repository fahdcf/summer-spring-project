import { render, screen } from '@testing-library/react';
import { describe, it, expect } from 'vitest';
import { useForm, type FieldErrors } from 'react-hook-form';
import type { ProductFormValues } from './ProductForm';
import { LocalizationFields } from './LocalizationFields';

function TestWrapper({
  defaultErrors = {},
}: {
  defaultErrors?: FieldErrors<ProductFormValues>;
}) {
  const { register } = useForm<ProductFormValues>({
    defaultValues: {
      translations: {
        fr: { title: '', description: '' },
        ar: { title: '', description: '' },
        en: { title: '', description: '' },
      },
    },
  });

  return <LocalizationFields register={register} errors={defaultErrors} />;
}

describe('LocalizationFields', () => {
  it('renders input fields for French, Arabic, and English locales', () => {
    render(<TestWrapper />);

    expect(screen.getByText('Titre français *')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('Tomates cerises')).toBeInTheDocument();
    expect(screen.getByText('Description française')).toBeInTheDocument();

    expect(screen.getByText('Titre arabe *')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('طماطم كرزية')).toBeInTheDocument();
    expect(screen.getByText('Description arabe')).toBeInTheDocument();

    expect(screen.getByText('Titre anglais *')).toBeInTheDocument();
    expect(screen.getByPlaceholderText('Cherry tomatoes')).toBeInTheDocument();
    expect(screen.getByText('Description anglaise')).toBeInTheDocument();
  });

  it('applies right-to-left text direction for the Arabic input container', () => {
    const { container } = render(<TestWrapper />);
    const rtlContainer = container.querySelector('[dir="rtl"]');
    expect(rtlContainer).toBeInTheDocument();
    expect(rtlContainer).toHaveTextContent('Titre arabe');
  });

  it('renders field validation error messages when present in errors object', () => {
    const mockErrors: FieldErrors<ProductFormValues> = {
      translations: {
        fr: { title: { type: 'required', message: 'Title is required for French' } },
        ar: { title: { type: 'required', message: 'Title is required for Arabic' } },
      },
    };

    render(<TestWrapper defaultErrors={mockErrors} />);

    expect(screen.getByText('Title is required for French')).toBeInTheDocument();
    expect(screen.getByText('Title is required for Arabic')).toBeInTheDocument();
  });
});