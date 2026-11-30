package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao.Requests;

// Corpo JSON do POST /usuarios/login
// Ex: { "email": "luiz@email.com", "senha": "123456" }
public record AutenticarRequest(String email, String senha) {}
