package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

public interface  CodificadorSenha {

        String codifica(String senhaPura);

        boolean confere(String senhaPura, String hash);
    }

