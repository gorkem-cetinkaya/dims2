# dims2

A Spring Boot demo from March 2025 for customers, accounts and loans. It has pages made with Thymeleaf and a REST API, and both go through the same services.

When a loan is created or edited, its amount is checked against the account balance at that moment. Loans do not change the balance. The demo does not track total debt. A customer or an account can be deleted once it has no loans left.

## Run

You need Java 17 and PostgreSQL. Create an empty database called `banking_db` and a user who may create tables in it. The tables are made at the first start.

```sh
export DB_USERNAME=your_user
read -rs DB_PASSWORD && export DB_PASSWORD
```

The second line waits for the password and doesn't show it. Type it, press Enter, and start the app.

```sh
./mvnw spring-boot:run
```

Open http://localhost:8080. The pages load Bootstrap from a CDN, so they need an internet connection. The API is described at http://localhost:8080/swagger-ui.html. If the database is somewhere else, set `DB_URL`, for example `jdbc:postgresql://localhost:5433/banking_db`.

Use sample data only. There is no login, so the app only listens on your own computer. Create a customer and an account, then add a loan from either page. Try an amount equal to the balance, then one cent more.

## Test

```sh
./mvnw test
```

The tests keep their data in memory with H2 and don't need PostgreSQL.

Earlier that month I built a smaller desktop version with JavaFX and JDBC.
