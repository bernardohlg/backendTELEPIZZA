package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Impostos;

import org.springframework.stereotype.Component;

// Imposto alternativo: 5% ate R$ 100,00 e 12% sobre o que passar disso
@Component
public class ImpostoProgressivo implements CalculoImposto {
    public static final String LEI = "LEI-20002";
    private static final double LIMITE = 10000; // centavos

    @Override
    public String getLei() { return LEI; }

    @Override
    public double calcula(double valorItens) {
        if (valorItens <= LIMITE) return valorItens * 0.05;
        return LIMITE * 0.05 + (valorItens - LIMITE) * 0.12;
    }
}
