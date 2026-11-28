package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.PoliticaDesconto;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PoliticaDescontoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.Descontos.EstrategiaDesconto;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DescontosService {

    @Autowired
    private PoliticaDescontoRepository repository;

    // UC3: Listar as políticas de desconto disponíveis
    public List<PoliticaDesconto> listarPoliticas() {
        return repository.findAll();
    }

    // UC4: Definir a política de desconto corrente
    public boolean definirPoliticaCorrente(String codigo) {
        var optPolitica = repository.findByCodigo(codigo);
        if (optPolitica.isEmpty()) {
            return false;
        }

        List<PoliticaDesconto> todas = repository.findAll();
        for (PoliticaDesconto p : todas) {
            boolean ehCorrente = p.getCodigo().equals(codigo);
            PoliticaDesconto atualizada = new PoliticaDesconto(p.getCodigo(), p.getDescricao(), p.getPercentual(),
                    ehCorrente);
            repository.salvar(atualizada);
        }
        return true;
    }

    // Estrategias de calculo (uma por codigo de politica)
    @Autowired
    private List<EstrategiaDesconto> estrategias;

    // UC6: calcula o desconto (em centavos) usando a politica corrente
    public double calculaDesconto(double valorItens, int pedidosRecentes) {
        return repository.findAll().stream()
                .filter(PoliticaDesconto::isCorrente)
                .findFirst()
                .flatMap(p -> estrategias.stream().filter(e -> e.getCodigo().equals(p.getCodigo())).findFirst())
                .map(e -> e.calcula(valorItens, pedidosRecentes))
                .orElse(0.0);
    }
}
