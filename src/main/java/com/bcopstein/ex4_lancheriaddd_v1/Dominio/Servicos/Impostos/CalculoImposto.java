package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Impostos;

// Estrategia de calculo de imposto. Cada imposto e identificado pelo numero da lei.
public interface CalculoImposto {
    String getLei();
    double calcula(double valorItens);
}
