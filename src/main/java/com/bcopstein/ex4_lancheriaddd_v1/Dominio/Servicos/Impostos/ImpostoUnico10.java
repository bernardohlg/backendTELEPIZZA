package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Impostos;

import org.springframework.stereotype.Component;

// Imposto atual da pizzaria: 10% sobre o somatorio dos itens
@Component
public class ImpostoUnico10 implements CalculoImposto {
    public static final String LEI = "LEI-10001";

    @Override
    public String getLei() { return LEI; }

    @Override
    public double calcula(double valorItens) {
        return valorItens * 0.10;
    }
}
