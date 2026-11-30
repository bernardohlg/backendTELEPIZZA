package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

// UC9: setor de entregas (interface para permitir trocar a simulacao por uma implementacao real)
public interface IEntregaService {
    // Pedido PRONTO chega na fila do setor de entregas
    void chegadaDePedido(Pedido p);
}
