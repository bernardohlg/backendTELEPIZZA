package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Descontos;

// Estrategia de desconto. O codigo deve ser o mesmo da PoliticaDesconto cadastrada.
public interface EstrategiaDesconto {
    String getCodigo();
    // valorItens em centavos; pedidosRecentes = pedidos do cliente nos ultimos 20 dias
    double calcula(double valorItens, int pedidosRecentes);
}
