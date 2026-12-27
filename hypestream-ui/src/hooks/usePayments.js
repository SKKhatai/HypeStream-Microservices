import { useQuery } from '@tanstack/react-query';
import { fetchPaymentByOrderId, fetchPayments } from '../api/payments';
import { useAuth } from './useAuth';

export function usePayments() {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: ['payments'],
    queryFn: ({ signal }) => fetchPayments({ signal }),
    enabled: isAuthenticated,
  });
}

export function usePaymentByOrderId(orderId, enabled = true) {
  const { isAuthenticated } = useAuth();
  return useQuery({
    queryKey: ['payment', String(orderId)],
    queryFn: ({ signal }) => fetchPaymentByOrderId(orderId, { signal }),
    enabled: isAuthenticated && Boolean(orderId) && enabled,
  });
}
