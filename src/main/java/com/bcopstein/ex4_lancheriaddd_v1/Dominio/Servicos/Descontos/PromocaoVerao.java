package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Descontos;

import org.springframework.stereotype.Component;

// 10% para qualquer cliente
@Component
public class PromocaoVerao implements EstrategiaDesconto {
    @Override
    public String getCodigo() { return "PromocaoVerao"; }

    @Override
    public double calcula(double valorItens, int pedidosRecentes) {
        return valorItens * 0.10;
    }
}
