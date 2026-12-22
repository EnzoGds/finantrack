package com.fintrack;

import java.time.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.Locale;
import java.util.List;
import java.util.Scanner;

public final class Main {
    private static final Locale PT_BR = Locale.forLanguageTag("pt-BR");

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            var service = new FinanTrackService(new ArquivoService(Path.of("transacoes.txt")));
            while (true) {
                System.out.println("""
                        
                        ==== FINANTRACK ====
                        1 - Cadastrar transação
                        2 - Listar transações
                        3 - Ver saldo
                        4 - Sair
                        5 - Buscar por categoria
                        6 - Excluir transação
                        7 - Editar transação
                        8 - Extrato mensal
                        Escolha uma opção:""");
                if (!scanner.hasNextLine()) break;
                String opcao = scanner.nextLine().trim();
                try {
                    switch (opcao) {
                        case "1" -> cadastrar(scanner, service);
                        case "2" -> listar(service.listarTransacoes());
                        case "3" -> {
                            System.out.println("==== SALDO ====");
                            System.out.printf(PT_BR, "Total de receitas: R$ %.2f%n", service.calcularTotalReceitas());
                            System.out.printf(PT_BR, "Total de despesas: R$ %.2f%n", service.calcularTotalDespesas());
                            System.out.printf(PT_BR, "Saldo: R$ %.2f%n", service.calcularSaldo());
                        }
                        case "4" -> { System.out.println("Encerrando FINANTRACK..."); return; }
                        case "5" -> listar(service.buscarPorCategoria(lerTexto(scanner, "Categoria:")));
                        case "6", "7" -> alterar(scanner, service, opcao.equals("7"));
                        case "8" -> {
                            var mes = YearMonth.parse(lerTexto(scanner, "Mês (AAAA-MM):"));
                            var itens = service.porMes(mes);
                            listar(itens);
                            var saldo = itens.stream()
                                    .map(t -> t.tipo().equals("RECEITA") ? t.valor() : t.valor().negate())
                                    .reduce(BigDecimal.ZERO, BigDecimal::add);
                            System.out.printf(PT_BR, "Saldo do mês: R$ %.2f%n", saldo);
                        }
                        default -> System.out.println("Opção inválida. Tente novamente.");
                    }
                } catch (IOException e) {
                    System.err.println("Não foi possível salvar: " + e.getMessage());
                } catch (DateTimeException e) {
                    System.err.println("Data ou mês inválido.");
                } catch (IllegalArgumentException e) {
                    System.err.println(e.getMessage());
                } catch (java.util.NoSuchElementException e) {
                    System.out.println("Entrada encerrada.");
                    break;
                }
            }
        } catch (IOException e) {
            System.err.println("Não foi possível carregar os dados: " + e.getMessage());
        }
    }

    private static void cadastrar(Scanner scanner, FinanTrackService service) throws IOException {
        String descricao = lerTexto(scanner, "Descrição:");
        BigDecimal valor = lerValor(scanner);
        String tipo = lerTipo(scanner);
        String categoria = lerTexto(scanner, "Categoria:");
        service.adicionar(new Transacao(descricao, valor, tipo, categoria, lerData(scanner, LocalDate.now())));
        System.out.println("Transação cadastrada com sucesso!");
    }

    private static void alterar(Scanner scanner, FinanTrackService service, boolean editar) throws IOException {
        var transacoes = service.listarTransacoes();
        listar(transacoes);
        if (transacoes.isEmpty()) return;
        System.out.println("Digite o número da transação:");
        int indice;
        try {
            indice = Integer.parseInt(scanner.nextLine().trim()) - 1;
        } catch (NumberFormatException e) {
            System.out.println("Número inválido.");
            return;
        }
        if (indice < 0 || indice >= transacoes.size()) {
            System.out.println("Número de transação inválido.");
            return;
        }
        if (editar) {
            String descricao = lerTexto(scanner, "Nova descrição:");
            BigDecimal valor = lerValor(scanner);
            String tipo = lerTipo(scanner);
            String categoria = lerTexto(scanner, "Nova categoria:");
            service.editar(indice, new Transacao(descricao, valor, tipo, categoria,
                    lerData(scanner, transacoes.get(indice).data())));
            System.out.println("Transação editada com sucesso!");
        } else {
            System.out.println("Tem certeza que deseja excluir? (S/N)");
            if (scanner.nextLine().trim().equalsIgnoreCase("S")) {
                service.excluirTransacao(indice);
                System.out.println("Transação excluída com sucesso!");
            } else {
                System.out.println("Exclusão cancelada.");
            }
        }
    }

    private static LocalDate lerData(Scanner scanner, LocalDate atual) {
        while (true) {
            System.out.println("Data AAAA-MM-DD (Enter mantém " + (atual == null ? "sem data" : atual) + "):");
            String entrada = scanner.nextLine().trim();
            if (entrada.isEmpty()) return atual;
            try {
                return LocalDate.parse(entrada);
            } catch (DateTimeException e) {
                System.out.println("Data inválida.");
            }
        }
    }

    private static void listar(List<Transacao> transacoes) {
        if (transacoes.isEmpty()) System.out.println("Nenhuma transação encontrada.");
        for (int i = 0; i < transacoes.size(); i++) {
            Transacao t = transacoes.get(i);
            System.out.printf(PT_BR, "%d - %s | R$ %.2f | %s | %s | %s%n",
                    i + 1, t.descricao(), t.valor(), t.tipo(), t.categoria(),
                    t.data() == null ? "sem data" : t.data());
        }
    }

    private static String lerTexto(Scanner scanner, String mensagem) {
        while (true) {
            System.out.println(mensagem);
            String texto = scanner.nextLine().trim();
            if (!texto.isBlank()) return texto;
            System.out.println("Este campo não pode ficar vazio.");
        }
    }

    private static BigDecimal lerValor(Scanner scanner) {
        while (true) {
            String entrada = lerTexto(scanner, "Valor (ex.: 25,50):").replace(',', '.');
            if (entrada.matches("[0-9]+(\\.[0-9]{1,2})?")) {
                BigDecimal valor = new BigDecimal(entrada);
                if (valor.signum() > 0) return valor;
            }
            System.out.println("Digite um valor positivo com até duas casas decimais.");
        }
    }

    private static String lerTipo(Scanner scanner) {
        while (true) {
            String tipo = lerTexto(scanner, "Tipo (RECEITA/DESPESA):").toUpperCase(Locale.ROOT);
            if (tipo.equals("RECEITA") || tipo.equals("DESPESA")) return tipo;
            System.out.println("Tipo inválido.");
        }
    }
}
