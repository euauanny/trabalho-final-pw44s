import axios from "axios";
import { api } from "@/lib/axios";
import type {
  Page,
  AdminUser,
  OrderSummary,
  OrderDetail,
  Dashboard,
  Role,
  Status,
  DocumentType,
} from "./types";
export function errorMessage(error: unknown): string {
  if (axios.isAxiosError(error))
    return (
      error.response?.data?.message ||
      (error.response?.status === 403
        ? "Seu perfil não tem permissão para esta operação."
        : "Não foi possível concluir. Verifique a conexão e tente novamente.")
    );
  return error instanceof Error
    ? error.message
    : "Não foi possível concluir a operação.";
}
export const adminApi = {
  dashboard: async () => (await api.get<Dashboard>("/admin/dashboard")).data,
  orders: async (params: Record<string, string | number>) =>
    (await api.get<Page<OrderSummary>>("/admin/orders", { params })).data,
  order: async (id: number) =>
    (await api.get<OrderDetail>(`/admin/orders/${id}`)).data,
  status: async (id: number, status: Status) =>
    (await api.patch<OrderDetail>(`/admin/orders/${id}/status`, { status }))
      .data,
  upload: async (id: number, type: DocumentType, file: File) => {
    const data = new FormData();
    data.append("file", file);
    data.append("type", type);
    return (await api.post(`/admin/orders/${id}/attachments`, data)).data;
  },
  file: async (orderId: number, id: number) =>
    (
      await api.get<Blob>(`/admin/orders/${orderId}/attachments/${id}`, {
        responseType: "blob",
      })
    ).data,
  users: async (page: number) =>
    (
      await api.get<Page<AdminUser>>("/admin/users", {
        params: { page, size: 10 },
      })
    ).data,
  access: async (id: number, active: boolean, role: Role) =>
    (await api.patch<AdminUser>(`/admin/users/${id}/access`, { active, role }))
      .data,
};
