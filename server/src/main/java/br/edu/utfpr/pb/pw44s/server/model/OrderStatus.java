package br.edu.utfpr.pb.pw44s.server.model;


public enum OrderStatus {
    AGUARDANDO_PAGAMENTO, PAGO, EM_SEPARACAO, EM_TRANSPORTE, ENTREGUE, CANCELADO;
    public boolean canTransitionTo(OrderStatus next) {
        if (next == null) return false;
        return switch (this) {
            case AGUARDANDO_PAGAMENTO -> next == PAGO || next == CANCELADO;
            case PAGO -> next == EM_SEPARACAO || next == CANCELADO;
            case EM_SEPARACAO -> next == EM_TRANSPORTE || next == CANCELADO;
            case EM_TRANSPORTE -> next == ENTREGUE;
            case ENTREGUE, CANCELADO -> false;
        };
    }
}
