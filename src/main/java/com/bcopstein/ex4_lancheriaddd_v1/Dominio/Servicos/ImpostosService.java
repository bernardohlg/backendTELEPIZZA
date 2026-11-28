package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Impostos.CalculoImposto;

// Servico de impostos: a lei usada vem da variavel de ambiente IMPOSTO_LEI
// (ver application.yaml: imposto.lei = ${IMPOSTO_LEI:LEI-10001})
@Service
public class ImpostosService {
    private final CalculoImposto impostoCorrente;

    public ImpostosService(List<CalculoImposto> impostos, @Value("${imposto.lei:LEI-10001}") String lei) {
        this.impostoCorrente = impostos.stream()
                .filter(i -> i.getLei().equals(lei))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Lei de imposto desconhecida: " + lei));
    }

    public String getLeiCorrente() {
        return impostoCorrente.getLei();
    }

    public double calculaImposto(double valorItens) {
        return impostoCorrente.calcula(valorItens);
    }
}
