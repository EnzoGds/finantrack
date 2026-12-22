package com.fintrack;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;

/** Dependency-free regression suite. Run with ./test.sh. */
public final class FinanTrackTest {
    private static int checks;

    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("finantrack-test-");
        try {
            Path file = temp.resolve("transacoes.txt");
            var storage = new ArquivoService(file);
            var service = new FinanTrackService(storage);
            equal(service.calcularSaldo(), money("0.00"));
            service.adicionarTransacao("Salário", money("2100.00"), "RECEITA", "Trabalho");
            service.adicionarTransacao("Mercado | pão", money("125.50"), "DESPESA", "Alimentação");
            service.adicionarTransacao("Café", money("0.10"), "DESPESA", "Alimentação");
            equal(service.calcularTotalReceitas(), money("2100.00"));
            equal(service.calcularTotalDespesas(), money("125.60"));
            equal(service.calcularSaldo(), money("1974.40"));
            equal(service.buscarPorCategoria("ALIMENT").size(), 2);
            equal(service.buscarPorCategoria("transporte").size(), 0);
            equal(new FinanTrackService(storage).listarTransacoes(), service.listarTransacoes());
            equal(service.editarTransacao(1, "Mercado", money("100.00"), "DESPESA", "Alimentação"), true);
            equal(service.calcularSaldo(), money("1999.90"));
            equal(service.excluirTransacao(2), true);
            equal(service.excluirTransacao(99), false);
            equal(service.editarTransacao(-1, "Inválido", money("1.00"), "RECEITA", "Teste"), false);
            equal(new FinanTrackService(storage).calcularSaldo(), money("2000.00"));
            invalid(() -> service.adicionarTransacao("Teste", money("-1.00"), "RECEITA", "Teste"));
            invalid(() -> service.adicionarTransacao("Teste", money("0.001"), "RECEITA", "Teste"));
            invalid(() -> service.adicionarTransacao("Teste", money("1.00"), "OUTRO", "Teste"));
            invalid(() -> service.adicionarTransacao(" ", money("1.00"), "RECEITA", "Teste"));
            equal(service.listarTransacoes().size(), 2);
            try {
                service.listarTransacoes().clear();
                throw new AssertionError("Mutable list returned");
            } catch (UnsupportedOperationException expected) { checks++; }

            Files.writeString(file, "QQ==|3.00|RECEITA|Qg==");
            var historico = new FinanTrackService(storage);
            var mes = java.time.YearMonth.of(2024, 2);
            var item = new Transacao("Teste", money("2"), "DESPESA", "C", mes.atEndOfMonth());
            historico.adicionar(item);
            equal(new FinanTrackService(storage).porMes(mes), java.util.List.of(item));
            equal(historico.porMes(mes.plusYears(1)).size(), 0);
            equal(historico.calcularSaldo(), money("1.00"));
            equal(storage.carregar().get(0).data() == null, true);

            Path broken = temp.resolve("broken.txt");
            Files.writeString(broken, "invalid content");
            try {
                new FinanTrackService(new ArquivoService(broken));
                throw new AssertionError("Corrupted file was accepted");
            } catch (IOException expected) { checks++; }
            equal(Files.readString(broken), "invalid content");

            Path failurePath = temp.resolve("blocked").resolve("data.txt");
            var failureService = new FinanTrackService(new ArquivoService(failurePath));
            Files.writeString(failurePath.getParent(), "not a directory");
            try {
                failureService.adicionarTransacao("Teste", money("1.00"), "RECEITA", "Teste");
                throw new AssertionError("Save should have failed");
            } catch (IOException expected) { checks++; }
            equal(failureService.listarTransacoes().size(), 0);
            System.out.println("PASS: " + checks + " checks");
        } finally {
            try (var paths = Files.walk(temp)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static BigDecimal money(String value) { return new BigDecimal(value); }
    private static void equal(Object actual, Object expected) {
        if (!expected.equals(actual)) throw new AssertionError("Expected " + expected + ", got " + actual);
        checks++;
    }
    private static void invalid(Checked action) throws Exception {
        try { action.run(); throw new AssertionError("Expected validation exception"); }
        catch (IllegalArgumentException expected) { checks++; }
    }
    @FunctionalInterface private interface Checked { void run() throws Exception; }
}
