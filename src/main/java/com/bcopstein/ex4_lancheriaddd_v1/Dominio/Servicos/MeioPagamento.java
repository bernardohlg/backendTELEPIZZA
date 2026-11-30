package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC9: meio de pagamento (interface para trocar o "fake" por uma implementacao definitiva)
public interface MeioPagamento {
    // true se o valor cobrado do pedido foi pago
    boolean efetuaPagamento(Pedido pedido);
}
