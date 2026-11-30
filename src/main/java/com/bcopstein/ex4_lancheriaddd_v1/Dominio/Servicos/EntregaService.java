package com.bcopstein.ex4_lancheriaddd_v1.Dominio.Servicos;

import java.time.LocalDateTime;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Dados.PedidoRepository;
import com.bcopstein.ex4_lancheriaddd_v1.Dominio.Entidades.Pedido;

import jakarta.annotation.PreDestroy;

// UC9: setor de entregas simulado (mesma ideia da cozinha).
// O pedido PRONTO aguarda na fila ate ser atribuido a um entregador livre (TRANSPORTE)
// e, depois do tempo de transporte, e entregue (ENTREGUE). Entregue, o entregador volta a ficar livre.
// Toda mudanca de estado e gravada no banco (status + historico com data/hora).
@Service
public class EntregaService implements IEntregaService {
    private final Queue<Pedido> filaEntregas = new LinkedBlockingQueue<>();
    private final Queue<String> entregadoresLivres = new LinkedList<>(List.of("Entregador 1", "Entregador 2"));
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private final PedidoRepository pedidoRepository;
    private final long tempoAtribuicaoMs;
    private final long tempoTransporteMs;

    public EntregaService(PedidoRepository pedidoRepository,
            @Value("${entrega.tempo-atribuicao-ms:2000}") long tempoAtribuicaoMs,
            @Value("${entrega.tempo-transporte-ms:5000}") long tempoTransporteMs) {
        this.pedidoRepository = pedidoRepository;
        this.tempoAtribuicaoMs = tempoAtribuicaoMs;
        this.tempoTransporteMs = tempoTransporteMs;
    }

    private void registraStatus(Pedido pedido, Pedido.Status status) {
        LocalDateTime agora = LocalDateTime.now();
        pedido.mudaStatus(status, agora);
        pedidoRepository.registraMudancaStatus(pedido.getId(), status, agora);
    }

    @Override
    public synchronized void chegadaDePedido(Pedido p) {
        filaEntregas.add(p);
        System.out.println("Pedido na fila de entregas: " + p);
        scheduler.schedule(this::atribuiEntregadores, tempoAtribuicaoMs, TimeUnit.MILLISECONDS);
    }

    // Enquanto houver pedido esperando e entregador livre, atribui e sai para entrega
    private synchronized void atribuiEntregadores() {
        while (!filaEntregas.isEmpty() && !entregadoresLivres.isEmpty()) {
            Pedido pedido = filaEntregas.poll();
            String entregador = entregadoresLivres.poll();
            registraStatus(pedido, Pedido.Status.TRANSPORTE);
            System.out.println(entregador + " saiu para entregar: " + pedido);
            scheduler.schedule(() -> pedidoEntregue(pedido, entregador), tempoTransporteMs, TimeUnit.MILLISECONDS);
        }
    }

    private synchronized void pedidoEntregue(Pedido pedido, String entregador) {
        registraStatus(pedido, Pedido.Status.ENTREGUE);
        System.out.println(entregador + " entregou: " + pedido);
        entregadoresLivres.add(entregador);
        atribuiEntregadores();
    }

    @PreDestroy
    public void encerra() {
        scheduler.shutdownNow();
    }
}
