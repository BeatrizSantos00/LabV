# AtlazDB — Back-end isolado

Projeto semestral de **Laboratório de Desenvolvimento de Banco de Dados V**.
Back-end `AtlazDB` (gestão de frota: usuários, viaturas, ordens de serviço e abastecimentos), isolado do
projeto original [AtlazDB/Atlaz-BackEnd](https://github.com/AtlazDB/Atlaz-BackEnd) e mantendo a mesma stack:
**Java 17, Maven, Spring Boot 3.5.11, Docker, PostgreSQL + Flyway**.

## Executar

```bash
# banco local (docker compose) + API em http://localhost:8080/api
mvn spring-boot:run -Dspring-boot.run.profiles=local

# ou tudo em container
docker build -t atlazdb .
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prod -e DB_PASSWORD=... atlazdb
```

Documentação Swagger: `http://localhost:8080/api/swagger-ui.html`.

## Testes

| Comando | O que roda |
|---|---|
| `mvn test` | Testes unitários (JUnit 5 + Mockito) + relatório e verificação do JaCoCo |
| `mvn verify -DskipUnitTests=true` | Somente testes de sistema (E2E) |
| `mvn verify` | Tudo |

* **Unitários** (`src/test/java/.../service`, `controller`, `dto`, `config`): cobrem linhas e ramos
  (JaCoCo exige **branch = 100 %** e **linhas ≥ 80 %**; o `Application.java` é excluído).
* **E2E** (`src/test/java/.../e2e/*IT.java`): REST-assured contra a API real, com **Testcontainers**
  (PostgreSQL 16) aplicando as migrations do Flyway. Cobrem fluxos principais, alternativos e de exceção de
  **todas** as APIs (auth, usuários, cidades, modelos, viaturas, ordens de serviço, abastecimentos e dashboard),
  validando **código HTTP, JSON Schema** (`src/test/resources/schemas`) e **valores retornados**.
  Precisam de Docker em execução.

## Pipeline (GitHub Actions — `.github/workflows/ci.yml`)

1. `unit-test` — `mvn test` (testes unitários + cobertura JaCoCo).
2. `static-analysis` — análise no SonarCloud com espera do Quality Gate (`sonar.qualitygate.wait=true`).
3. `system-test` — `mvn verify -DskipUnitTests=true` (E2E com Testcontainers).

## Configuração do SonarCloud (uma vez)

1. Em <https://sonarcloud.io>, importe o repositório `LabV`. Confira a **organization** e a **project key**
   mostradas lá e, se forem diferentes, ajuste `sonar.organization` e `sonar.projectKey` no `pom.xml`.
2. Em *My Account → Security*, gere um token e salve no GitHub em
   *Settings → Secrets and variables → Actions* com o nome **`SONAR_TOKEN`**.
3. No projeto, desative a *Automatic Analysis* (*Administration → Analysis Method*), pois a análise é feita pelo CI.
4. Crie o Quality Gate (*Quality Gates → Create*), marque-o como padrão do projeto e adicione as condições:

   | Métrica | Condição |
   |---|---|
   | Coverage on New Code / Coverage | > 75 % |
   | Condition Coverage (branches) | = 100 % |
   | Bugs | = 0 |
   | Vulnerabilities | = 0 |
   | Duplicated Lines (%) | < 5 % |
   | Blocker issues | = 0 |
   | Critical issues | = 0 |
   | Major issues | < 5 |
   | Minor issues | < 5 |
   | Info issues | < 5 |

   > As condições de cobertura e de *issues* devem usar o escopo **Overall Code** para valer para o projeto todo.

## Mudanças em relação ao projeto original

Para atingir 100 % de cobertura de ramos e zerar os *code smells*, o código recebeu pequenos ajustes de
comportamento, todos cobertos por testes:

* Erros agora são tratados de forma central (`GlobalExceptionHandler`): 404 (não encontrado), 422 (regra de
  negócio), 401 (login inválido), 409 (violação de integridade) e 400 (dados inválidos), sempre com corpo
  `{"status": ..., "message": ...}`.
* Serviços lançam exceções específicas em vez de retornar `null`/`Optional` vazio.
* O cálculo de consumo médio foi extraído para `FuelConsumptionCalculator`.
* Entidades usam apenas `@Data` + `lombok.config` (`addLombokGeneratedAnnotation`), de forma que código gerado
  não entra na cobertura.
