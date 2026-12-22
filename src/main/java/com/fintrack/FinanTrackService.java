package com.fintrack;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Application business rules, independent of the console interface. */
public final class FinanTrackService {
    private final ArquivoService arquivo;
    private List<Transacao> transacoes;

    public FinanTrackService(ArquivoService arquivo) throws IOException {
        this.arquivo = arquivo;
        this.transacoes = new ArrayList<>(arquivo.carregar());
    }

    public void adicionarTransacao(String descricao, BigDecimal valor, String tipo, String categoria) throws IOException {
        adicionar(new Transacao(descricao, valor, tipo, categoria));
    }

    public List<Transacao> porMes(java.time.YearMonth mes) {
        return transacoes.stream()
                .filter(t -> t.data() != null && java.time.YearMonth.from(t.data()).equals(mes))
                .toList();
    }

    public void adicionar(Transacao item) throws IOException {
        List<Transacao> novas = new ArrayList<>(transacoes);
        novas.add(item);
        persistir(novas);
    }

    public List<Transacao> listarTransacoes() {
        return List.copyOf(transacoes);
    }

    public List<Transacao> buscarPorCategoria(String categoria) {
        String busca = categoria.toLowerCase(Locale.ROOT).trim();
        return transacoes.stream()
                .filter(t -> t.categoria().toLowerCase(Locale.ROOT).contains(busca))
                .toList();
    }

    public boolean excluirTransacao(int indice) throws IOException {
        if (!indiceValido(indice)) return false;
        List<Transacao> novas = new ArrayList<>(transacoes);
        novas.remove(indice);
        persistir(novas);
        return true;
    }

    public boolean editarTransacao(int indice, String descricao, BigDecimal valor, String tipo, String categoria) throws IOException {
        if (!indiceValido(indice)) return false;
        return editar(indice, new Transacao(descricao, valor, tipo, categoria, transacoes.get(indice).data()));
    }

    public boolean editar(int indice, Transacao item) throws IOException {
        if (!indiceValido(indice)) return false;
        List<Transacao> novas = new ArrayList<>(transacoes);
        novas.set(indice, item);
        persistir(novas);
        return true;
    }

    private boolean indiceValido(int indice) {
        return indice >= 0 && indice < transacoes.size();
    }

    private void persistir(List<Transacao> novas) throws IOException {
        arquivo.salvar(novas);
        transacoes = novas;
    }

    private BigDecimal total(String tipo) {
        return transacoes.stream().filter(t -> t.tipo().equals(tipo))
                .map(Transacao::valor).reduce(new BigDecimal("0.00"), BigDecimal::add);
    }

    public BigDecimal calcularTotalReceitas() { return total("RECEITA"); }
    public BigDecimal calcularTotalDespesas() { return total("DESPESA"); }
    public BigDecimal calcularSaldo() { return calcularTotalReceitas().subtract(calcularTotalDespesas()); }
}
