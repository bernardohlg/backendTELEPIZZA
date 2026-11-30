package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Pedido {
    public enum Status {
        NOVO,
        APROVADO,
        PAGO,
        AGUARDANDO,
        PREPARACAO,
        PRONTO,
        TRANSPORTE,
        ENTREGUE,
        CANCELADO   // UC8: cancelado pelo cliente (so se estava APROVADO)
    }
    private long id;
    private Cliente cliente;
    private String enderecoEntrega;
    private LocalDateTime dataHoraCriacao;
    private LocalDateTime dataHoraPagamento;
    private List<ItemPedido> itens;
    private Status status;
    private double valor;
    private double impostos;
    private double desconto;
    private double valorCobrado;
    // UC9: historico das mudancas de estado (estado + data/hora)
    private final List<MudancaStatus> historico = new ArrayList<>();

    public Pedido(long id, Cliente cliente, LocalDateTime dataHoraPagamento, List<ItemPedido> itens,
            Pedido.Status status, double valor, double impostos, double desconto, double valorCobrado) {
        this.id = id;
        this.cliente = cliente;
        this.dataHoraPagamento = dataHoraPagamento;
        this.itens = itens;
        this.status = status;
        this.valor = valor;
        this.impostos = impostos;
        this.desconto = desconto;
        this.valorCobrado = valorCobrado;
    }

    // UC6: construtor para um pedido novo, ainda nao submetido
    public Pedido(Cliente cliente, String enderecoEntrega, List<ItemPedido> itens) {
        if (itens == null || itens.isEmpty())
            throw new IllegalArgumentException("Pedido sem itens");
        this.cliente = cliente;
        this.enderecoEntrega = enderecoEntrega;
        this.itens = itens;
        this.status = Status.NOVO;
        this.dataHoraCriacao = LocalDateTime.now();
    }

    // UC7/UC8: construtor usado pelo repositorio para remontar um pedido salvo no banco
    public Pedido(long id, Cliente cliente, String enderecoEntrega, LocalDateTime dataHoraCriacao,
            LocalDateTime dataHoraPagamento, List<ItemPedido> itens, Pedido.Status status,
            double valor, double desconto, double impostos, double valorCobrado) {
        this.id = id;
        this.cliente = cliente;
        this.enderecoEntrega = enderecoEntrega;
        this.dataHoraCriacao = dataHoraCriacao;
        this.dataHoraPagamento = dataHoraPagamento;
        this.itens = itens;
        this.status = status;
        this.valor = valor;
        this.desconto = desconto;
        this.impostos = impostos;
        this.valorCobrado = valorCobrado;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public Cliente getCliente() { return cliente; }

    public String getEnderecoEntrega() { return enderecoEntrega; }

    public LocalDateTime getDataHoraCriacao() { return dataHoraCriacao; }

    public LocalDateTime getDataHoraPagamento() { return dataHoraPagamento; }

    public List<ItemPedido> getItens() { return itens; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public double getValor() { return valor; }
    public double getImpostos() { return impostos; }
    public double getDesconto() { return desconto; }
    public double getValorCobrado() { return valorCobrado; }

    // UC6: registra os valores calculados (em centavos)
    public void defineValores(double valor, double desconto, double impostos, double valorCobrado) {
        this.valor = valor;
        this.desconto = desconto;
        this.impostos = impostos;
        this.valorCobrado = valorCobrado;
    }

    // UC8: regra de negocio - so pode cancelar pedido APROVADO e ainda nao pago
    public boolean podeSerCancelado() {
        return status == Status.APROVADO;
    }

    public void cancelar() {
        if (!podeSerCancelado())
            throw new IllegalStateException("Pedido " + id + " esta " + status + " e nao pode mais ser cancelado");
        this.status = Status.CANCELADO;
    }

    // UC9: regra de negocio - so pode pagar pedido APROVADO (nao pago e nao cancelado)
    public boolean podeSerPago() {
        return status == Status.APROVADO;
    }

    public void pagar(LocalDateTime dataHora) {
        if (!podeSerPago())
            throw new IllegalStateException("Pedido " + id + " esta " + status + " e nao pode ser pago");
        this.dataHoraPagamento = dataHora;
        mudaStatus(Status.PAGO, dataHora);
    }

    // UC9: muda o estado e registra a mudanca no historico do pedido
    public synchronized void mudaStatus(Status novoStatus, LocalDateTime dataHora) {
        this.status = novoStatus;
        this.historico.add(new MudancaStatus(novoStatus, dataHora));
    }

    public synchronized List<MudancaStatus> getHistorico() { return List.copyOf(historico); }

    // usado pelo repositorio para remontar o historico salvo no banco
    public synchronized void defineHistorico(List<MudancaStatus> mudancas) {
        historico.clear();
        historico.addAll(mudancas);
    }

    // UC10: data/hora em que o pedido entrou num estado (null se nunca entrou)
    public synchronized LocalDateTime dataHoraDoStatus(Status s) {
        LocalDateTime resultado = null;
        for (MudancaStatus m : historico) {
            if (m.status() == s) resultado = m.dataHora();
        }
        return resultado;
    }

    @Override
    public String toString() {
        return "Pedido [id=" + id + ", status=" + status + ", valorCobrado=" + valorCobrado + "]";
    }
}
