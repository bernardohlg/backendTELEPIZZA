package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.AutenticarRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.AutenticarResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.CodificadorSenha;

// UC12: usuario se autentica no sistema (email + senha).
// Lanca IllegalArgumentException se faltar email/senha e
// CredenciaisInvalidasException se o email nao existir ou a senha nao conferir.
@Component
public class AutenticarUC {
    private final ClientesRepository clientesRepository;
    private final CodificadorSenha codificadorSenha;

    public AutenticarUC(ClientesRepository clientesRepository, CodificadorSenha codificadorSenha) {
        this.clientesRepository = clientesRepository;
        this.codificadorSenha = codificadorSenha;
    }

    public AutenticarResponse run(AutenticarRequest request) {
        if (request == null || request.email() == null || request.email().isBlank()
                || request.senha() == null || request.senha().isBlank())
            throw new IllegalArgumentException("Informe email e senha");

        Cliente cliente = clientesRepository.recuperaPorEmail(request.email().trim());

        // Mesma excecao para "email nao existe" e "senha errada",
        // para nao revelar quais emails estao cadastrados.
        if (cliente == null || !codificadorSenha.confere(request.senha(), cliente.getSenha()))
            throw new CredenciaisInvalidasException();

        return new AutenticarResponse(cliente.getCpf(), cliente.getNome(), cliente.getEmail());
    }
}
