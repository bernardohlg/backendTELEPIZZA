package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

import org.springframework.stereotype.Component;

import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests.CadastrarClienteRequest;
import com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses.CadastrarClienteResponse;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.ClientesRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Cliente;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos.CodificadorSenha;

// UC11: usuario anonimo se cadastra como cliente.
// Lanca IllegalArgumentException se os dados forem invalidos
// e ClienteJaCadastradoException se cpf ou email ja existirem.
@Component
public class CadastrarClienteUC {
    private static final int TAMANHO_MINIMO_SENHA = 6;

    private final ClientesRepository clientesRepository;
    private final CodificadorSenha codificadorSenha;

    public CadastrarClienteUC(ClientesRepository clientesRepository, CodificadorSenha codificadorSenha) {
        this.clientesRepository = clientesRepository;
        this.codificadorSenha = codificadorSenha;
    }

    public CadastrarClienteResponse run(CadastrarClienteRequest request) {
        if (request == null)
            throw new IllegalArgumentException("Dados de cadastro ausentes");

        String email = obrigatorio(request.email(), "email");
        String nome = obrigatorio(request.nome(), "nome");
        String cpf = obrigatorio(request.cpf(), "cpf");
        String celular = obrigatorio(request.celular(), "celular");

        if (!email.contains("@"))
            throw new IllegalArgumentException("Email invalido");
        if (request.senha() == null || request.senha().length() < TAMANHO_MINIMO_SENHA)
            throw new IllegalArgumentException(
                    "A senha deve ter no minimo " + TAMANHO_MINIMO_SENHA + " caracteres");

        if (clientesRepository.recuperaPorCpf(cpf) != null)
            throw new ClienteJaCadastradoException("Ja existe cliente com o cpf " + cpf);
        if (clientesRepository.recuperaPorEmail(email) != null)
            throw new ClienteJaCadastradoException("Ja existe cliente com o email " + email);

        String endereco = request.endereco() == null ? null : request.endereco().trim();
        String hash = codificadorSenha.codifica(request.senha());

        clientesRepository.salva(new Cliente(cpf, nome, celular, endereco, email, hash));

        return new CadastrarClienteResponse(cpf, nome, celular, endereco, email);
    }

    private String obrigatorio(String valor, String campo) {
        if (valor == null || valor.isBlank())
            throw new IllegalArgumentException("Campo obrigatorio: " + campo);
        return valor.trim();
    }
}
