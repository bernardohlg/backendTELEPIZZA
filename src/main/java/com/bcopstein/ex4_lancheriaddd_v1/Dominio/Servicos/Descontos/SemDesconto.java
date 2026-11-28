package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Descontos;

import org.springframework.stereotype.Component;

@Component
public class SemDesconto implements EstrategiaDesconto {
    @Override
    public String getCodigo() { return "DESC02"; }

    @Override
    public double calcula(double valorItens, int pedidosRecentes) {
        return 0.0;
    }
}
