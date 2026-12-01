# Aula 15 — Testes de Software e Cobertura com JaCoCo

## Projeto
Eventos 2026 — Java 21, Spring Boot, JUnit e Maven.

## Objetivo
Avaliar o funcionamento dos testes automatizados e medir a cobertura do código com JaCoCo.

## Testes implementados
Foi criada a classe ContaAcessoTest, com nove execuções de testes unitários.

Os cenários verificam:
- Criação de conta ativa e normalização do login.
- Rejeição de login nulo ou em branco.
- Alteração e validação do hash da senha.
- Concessão e substituição de perfis.
- Bloqueio e reativação de contas.

Os testes são executados sem iniciar o contexto Spring.

## Resultado da execução
Comando: ./mvnw clean verify

- Testes executados: 77
- Falhas: 0
- Erros: 0
- Classes analisadas pelo JaCoCo: 75
- Resultado final: BUILD SUCCESS

## Cobertura JaCoCo
- Instruções: 72%
- Linhas: aproximadamente 76,6%
- Branches: 50%

## Critérios mínimos
- Cobertura de linhas: 70%
- Cobertura de branches: 40%

Os limites foram atingidos. Esses valores permitem detectar regressões gerais de cobertura sem exigir um percentual artificial de 100%.

## Análise e riscos
Os testes de ContaAcesso protegem regras relacionadas à autenticação e aos perfis de acesso.

A cobertura indica quais trechos foram exercitados, mas não garante ausência de defeitos. Também é importante manter testes de API e segurança que verifiquem acessos permitidos e negados.

## Limitações observadas
Os logs da execução mostram que o profile de testes utiliza H2 em memória. Isso não substitui a validação específica de comportamentos do PostgreSQL.

O ciclo TDD foi demonstrado: RED (9 testes, 1 falha esperada), GREEN (9 testes aprovados) e REFACTOR (77 testes aprovados na suíte completa, com cobertura validada).

## Conclusão
A suíte existente foi executada com sucesso, os testes unitários foram ampliados e o JaCoCo gerou um relatório válido, com os limites mínimos de cobertura aprovados.

## Teste de integração com PostgreSQL real

Foi criado o profile postgres-test, utilizando o banco eventos2026_test, separado do ambiente de desenvolvimento.

A classe PostgresIntegracaoIT verifica a conexão com PostgreSQL e consulta o repositório PessoaRepository.

Comando executado:
./mvnw -Dtest=PostgresIntegracaoIT test

Resultado:
- Testes executados: 1
- Falhas: 0
- Erros: 0
- BUILD SUCCESS

Esse teste foi executado separadamente da suíte principal, que utiliza H2 e contém 77 testes.

## Evidências do ciclo TDD

RED: 9 testes executados, com 1 falha esperada.
GREEN: 9 testes aprovados após a correção.
REFACTOR: 77 testes aprovados após a reorganização do código.
