package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Descontos;

import org.springframework.stereotype.Component;

// 7% para clientes com mais de 3 pedidos nos ultimos 20 dias
@Component
public class DescontoFidelidade implements EstrategiaDesconto {
    @Override
    public String getCodigo() { return "DESC01"; }

    @Override
    public double calcula(double valorItens, int pedidosRecentes) {
        return pedidosRecentes > 3 ? valorItens * 0.07 : 0.0;
    }
}
