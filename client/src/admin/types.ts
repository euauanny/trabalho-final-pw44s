export type Role = "ADMIN" | "OPERADOR" | "VISUALIZADOR";
export const statuses = [
  "AGUARDANDO_PAGAMENTO",
  "PAGO",
  "EM_SEPARACAO",
  "EM_TRANSPORTE",
  "ENTREGUE",
  "CANCELADO",
] as const;
export type Status = (typeof statuses)[number];
export const labels: Record<Status, string> = {
  AGUARDANDO_PAGAMENTO: "Aguardando pagamento",
  PAGO: "Pago",
  EM_SEPARACAO: "Em separação",
  EM_TRANSPORTE: "Em transporte",
  ENTREGUE: "Entregue",
  CANCELADO: "Cancelado",
};
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}
export interface AdminUser {
  id: number;
  username: string;
  displayName: string;
  email: string;
  active: boolean;
  role: Role | null;
}
export interface Customer {
  id: number;
  name: string;
  email: string;
}
export interface OrderSummary {
  id: number;
  date: string;
  status: Status;
  customer: Customer;
  total: number;
}
export type DocumentType = "NOTA_FISCAL" | "COMPROVANTE_PAGAMENTO" | "OUTRO";
export interface Attachment {
  id: number;
  type: DocumentType;
  filename: string;
  contentType: string;
  size: number;
  uploadedAt: string;
}
export interface OrderDetail extends OrderSummary {
  deliveryAddress: string;
  items: { productId: number; name: string; price: number; quantity: number }[];
  attachments: Attachment[];
  history: {
    id: number;
    actorName: string;
    changedAt: string;
    previousStatus: Status;
    newStatus: Status;
  }[];
  allowedTransitions: Status[];
}
export interface Dashboard {
  counts: Record<Status, number>;
  monthlySales: { month: string; total: number }[];
}
export const money = (value: number) =>
  value.toLocaleString("pt-BR", { style: "currency", currency: "BRL" });
export const dateTime = (value: string) =>
  new Date(value).toLocaleString("pt-BR");
