import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import {
  createProduct,
  fetchProductById,
  fetchProductBySku,
  fetchProducts,
} from '../api/products';

export const PRODUCT_QUERY_KEYS = {
  all: ['products'],
  byId: (id) => ['products', 'id', String(id)],
  bySku: (sku) => ['products', 'sku', sku],
};

export function useProducts() {
  return useQuery({
    queryKey: PRODUCT_QUERY_KEYS.all,
    queryFn: ({ signal }) => fetchProducts({ signal }),
    staleTime: 15_000,
  });
}

export function useProductById(id, enabled = true) {
  return useQuery({
    queryKey: PRODUCT_QUERY_KEYS.byId(id),
    queryFn: ({ signal }) => fetchProductById(id, { signal }),
    enabled: Boolean(id) && enabled,
  });
}

export function useProductBySku(sku, enabled = true) {
  return useQuery({
    queryKey: PRODUCT_QUERY_KEYS.bySku(sku),
    queryFn: ({ signal }) => fetchProductBySku(sku, { signal }),
    enabled: Boolean(sku) && enabled,
  });
}

export function useCreateProduct() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createProduct,
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: PRODUCT_QUERY_KEYS.all });
    },
  });
}
