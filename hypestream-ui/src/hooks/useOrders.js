import { useEffect, useRef } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { createOrder, fetchOrderById, fetchOrders } from '../api/orders';
import { PRODUCT_QUERY_KEYS } from './useProducts';
import { useAuth } from './useAuth';

export const ORDER_QUERY_KEYS = {
  all: ['orders'],
  byId: (id) => ['orders', String(id)],
};

export function useOrders() {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: ORDER_QUERY_KEYS.all,
    queryFn: ({ signal }) => fetchOrders({ signal }),
    enabled: isAuthenticated,
    refetchInterval: (query) => {
      const orders = query.state.data;
      const hasPending = Array.isArray(orders) && orders.some((o) => o.status === 'PENDING');
      return hasPending ? 1500 : false;
    },
  });
}

/**
 * Fetches a single order and polls every 1.5s while status is PENDING.
 * Refreshes catalog stock and payment state once the SAGA reaches a terminal status.
 */
export function useOrderTracker(orderId) {
  const { isAuthenticated } = useAuth();
  const queryClient = useQueryClient();
  const prevStatusRef = useRef(null);

  const query = useQuery({
    queryKey: ORDER_QUERY_KEYS.byId(orderId),
    queryFn: ({ signal }) => fetchOrderById(orderId, { signal }),
    enabled: isAuthenticated && Boolean(orderId),
    refetchInterval: (q) => (q.state.data?.status === 'PENDING' ? 1500 : false),
  });

  const currentStatus = query.data?.status;
  useEffect(() => {
    if (prevStatusRef.current === 'PENDING' && currentStatus && currentStatus !== 'PENDING') {
      queryClient.invalidateQueries({ queryKey: PRODUCT_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ORDER_QUERY_KEYS.all });
      queryClient.invalidateQueries({ queryKey: ['payment', String(orderId)] });
    }
    prevStatusRef.current = currentStatus || null;
  }, [currentStatus, orderId, queryClient]);

  return query;
}

export function useCreateOrder() {
  const queryClient = useQueryClient();
  return useMutation({
    mutationFn: createOrder,
    onSuccess: (createdOrder) => {
      queryClient.invalidateQueries({ queryKey: ORDER_QUERY_KEYS.all });
      if (createdOrder?.id) {
        queryClient.setQueryData(ORDER_QUERY_KEYS.byId(createdOrder.id), createdOrder);
      }
    },
  });
}
