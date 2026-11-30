package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC9: pagamento "fake" - conforme o enunciado, sempre responde que o pagamento foi efetuado
@Component
public class MeioPagamentoFake implements MeioPagamento {
    @Override
    public boolean efetuaPagamento(Pedido pedido) {
        System.out.println("Pagamento (fake) aprovado: pedido " + pedido.getId() + " - " + pedido.getValorCobrado() + " centavos");
        return true;
    }
}
