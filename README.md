# FinanTrack

FinanTrack is a lightweight personal finance manager built with Java 21. Choose between a standalone console and a local Spring Boot dashboard backed by PostgreSQL.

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
8 - Extrato mensal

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

Data is stored in `transacoes.txt` in the working directory. This file is excluded from version control. Base64 protects delimiters in text fields; it is **not encryption**. The application is intended for local, single-user use. The console reads previous four-field records as undated. These count towards the overall balance only until edited. Enter dates as YYYY-MM-DD and months as YYYY-MM.

## Web dashboard

Install PostgreSQL and create a dedicated user and database. For example, in psql as an administrator:

```sql
CREATE ROLE finantrack LOGIN;
\password finantrack
CREATE DATABASE finantrack OWNER finantrack;
```

After building with Maven, run in Bash:

```bash
read -rsp 'Database password: ' DB_PASSWORD
export DB_PASSWORD
java -jar target/finantrack-1.0.0-web.jar
```

Open http://127.0.0.1:8080. The table is created automatically. Override DB_USER and DB_URL for other PostgreSQL settings. The dashboard starts with a separate database and does not import or modify console files. Keep the service on loopback for single-user use. Create an account on the sign-in page. Spring Security uses session cookies, CSRF protection and BCrypt. Each account sees only its own records. Previously unassigned database records stay private and inaccessible until manually attributed by a database administrator. The console remains independent. This local application is not configured for public production use.

Click a category or month in the charts to filter the statement. Use Limpar filtros to reset the view.

Use GET /api/transacoes?mes=2026-12&categoria=mercado (both filters optional), POST /api/transacoes, PUT /api/transacoes/{id} or DELETE /api/transacoes/{id}. Example JSON for POST and PUT:

```json
{"descricao":"Pão","valor":"8.50","tipo":"DESPESA","categoria":"Mercado","data":"2026-12-01"}
```

Use RECEITA for income. Amounts are decimal strings. Filtered totals are calculated in integer cents. Run `mvn test` for API tests using H2 in PostgreSQL mode.

## Project background

Originally developed as a Java learning project by Enzo Gabriel. This portfolio version reconstructs the original console application with AI-assisted improvements to validation, persistence, decimal arithmetic, testing and documentation.
