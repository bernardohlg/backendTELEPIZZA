package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Responses;

public record CadastrarClienteResponse(String cpf, String nome, String celular,
        String endereco, String email) {
}
