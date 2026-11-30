package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.time.LocalDateTime;
import java.util.Queue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

import jakarta.annotation.PreDestroy;

// UC9: cozinha simulada. O pedido pago entra na fila (AGUARDANDO), e preparado um de cada vez
// (PREPARACAO) e, quando fica PRONTO, e encaminhado para o setor de entregas.
// Toda mudanca de estado e gravada no banco (status + historico com data/hora).
@Service
public class CozinhaService implements ICozinhaService {
    private Queue<Pedido> filaEntrada;
    private Pedido emPreparacao;
    private Queue<Pedido> filaSaida;

    private ScheduledExecutorService scheduler;

    private final PedidoRepository pedidoRepository;
    private final IEntregaService entregaService;
    private final long tempoPreparoMs;
    private final long intervaloEntrePedidosMs;

    public CozinhaService(PedidoRepository pedidoRepository, IEntregaService entregaService,
            @Value("${cozinha.tempo-preparo-ms:5000}") long tempoPreparoMs,
            @Value("${cozinha.intervalo-entre-pedidos-ms:1000}") long intervaloEntrePedidosMs) {
        this.pedidoRepository = pedidoRepository;
        this.entregaService = entregaService;
        this.tempoPreparoMs = tempoPreparoMs;
        this.intervaloEntrePedidosMs = intervaloEntrePedidosMs;
        filaEntrada = new LinkedBlockingQueue<Pedido>();
        emPreparacao = null;
        filaSaida = new LinkedBlockingQueue<Pedido>();
        scheduler = Executors.newSingleThreadScheduledExecutor();
    }

    private void registraStatus(Pedido pedido, Pedido.Status status) {
        LocalDateTime agora = LocalDateTime.now();
        pedido.mudaStatus(status, agora);
        pedidoRepository.registraMudancaStatus(pedido.getId(), status, agora);
    }

    private synchronized void colocaEmPreparacao(Pedido pedido){
        registraStatus(pedido, Pedido.Status.PREPARACAO);
        emPreparacao = pedido;
        System.out.println("Pedido em preparacao: "+pedido);
        // Agenda pedidoPronto para ser chamado depois do tempo de preparo
        scheduler.schedule(() -> pedidoPronto(), tempoPreparoMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void chegadaDePedido(Pedido p) {
        registraStatus(p, Pedido.Status.AGUARDANDO);
        filaEntrada.add(p);
        System.out.println("Pedido na fila de entrada: "+p);
        if (emPreparacao == null) {
            colocaEmPreparacao(filaEntrada.poll());
        }
    }

    @Override
    public synchronized void pedidoPronto() {
        registraStatus(emPreparacao, Pedido.Status.PRONTO);
        filaSaida.add(emPreparacao);
        System.out.println("Pedido na fila de saida: "+emPreparacao);
        // Pedido pronto vai para a fila do setor de entregas
        entregaService.chegadaDePedido(filaSaida.poll());
        emPreparacao = null;
        // Se tem pedidos na fila, programa a preparacao do proximo
        if (!filaEntrada.isEmpty()){
            Pedido prox = filaEntrada.poll();
            emPreparacao = prox; // reserva a cozinha para nao comecar dois pedidos ao mesmo tempo
            scheduler.schedule(() -> colocaEmPreparacao(prox), intervaloEntrePedidosMs, TimeUnit.MILLISECONDS);
        }
    }

    @PreDestroy
    public void encerra() {
        scheduler.shutdownNow();
    }
}
