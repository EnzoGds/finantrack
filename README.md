# FinanTrack

FinanTrack is a lightweight personal finance manager built with Java 21. It runs in the terminal and helps users record, organize and review income and expenses without relying on an external database.

## Features

- Register, list, edit and delete transactions.
- Track income, expenses and the current balance in Brazilian reais (BRL).
- Search transactions by category (case-insensitive).
- Validate required fields, transaction types and monetary amounts.
- Keep transaction history in a local UTF-8 text file.
- Use `BigDecimal` for exact decimal arithmetic and avoid floating-point rounding errors.

## Getting started

**Requirements:** Java 21 and Maven 3.9+.

Clone the repository and open its directory, then run:

```bash
mvn clean package
java -jar target/finantrack-1.0.0.jar
```

Alternatively, open the Maven project in IntelliJ IDEA and run `com.fintrack.Main`.

### Example (fictional data)

```text
==== FINANTRACK ====
1 - Cadastrar transação
2 - Listar transações
3 - Ver saldo
4 - Sair
5 - Buscar por categoria
6 - Excluir transação
7 - Editar transação

==== SALDO ====
Total de receitas: R$ 2100,00
Total de despesas: R$ 125,50
Saldo: R$ 1974,50
```

The console interface is in Brazilian Portuguese; this documentation is in English.

## Architecture

| Class | Responsibility |
| --- | --- |
| `Main` | Console interface, input validation and menu |
| `Transacao` | Immutable transaction model with business validation |
| `FinanTrackService` | Transaction operations and balance calculations |
| `ArquivoService` | File-based persistence, UTF-8 and Base64 text encoding |

## Tests

The dependency-free regression suite checks transaction operations, decimal arithmetic, validation, persistence, and failure handling.

```bash
bash test.sh
```

The GitHub Actions workflow runs the suite and packages the application using Maven.

## Data and limitations

Data is stored in `transacoes.txt` in the working directory. This file is excluded from version control. Base64 protects delimiters in text fields; it is **not encryption**. The application is intended for local, single-user use. Compatibility with transaction files from earlier versions is not guaranteed, and no database or web interface is included yet.

## Roadmap

- Transaction dates and monthly filtering
- PostgreSQL persistence
- Spring Boot REST API
- Web interface

## Project background

Originally developed as a Java learning project by Enzo Gabriel. This portfolio version reconstructs the original console application with AI-assisted improvements to validation, persistence, decimal arithmetic, testing and documentation.
