package com.bcopstein.ex4_lancheriaddd_v1.Aplicacao;

public class CredenciaisInvalidasException extends RuntimeException {
    public CredenciaisInvalidasException() {
        super("Email ou senha invalidos");
    }
}
