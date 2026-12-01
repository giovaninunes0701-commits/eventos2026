# Relatório — Aula 16

## Tema
Ciclo de vida dos tokens: renovação, rotação, inatividade e revogação.

## Objetivo
Implementar sessões renováveis na API Eventos 2026, utilizando JWT para acesso e refresh tokens opacos para renovação.

## Implementação

- Access token JWT com validade de 30 minutos.
- Refresh token aleatório com SecureRandom.
- Armazenamento somente do hash SHA-256.
- Expiração por inatividade: 30 minutos.
- Expiração absoluta: 8 horas.
- Identificação da família por UUID.
- Rotação do refresh token a cada renovação.
- Detecção de reutilização e revogação da família.
- Bloqueio da renovação para contas inativas.
- Transações e bloqueio pessimista.
- Logout da sessão atual e logout global.
- Migração Liquibase 007.
- Documentação dos endpoints no OpenAPI.

## Endpoints

POST /api/autenticacao/login
POST /api/autenticacao/refresh
POST /api/autenticacao/logout
POST /api/autenticacao/logout-todos

## Testes executados

Suíte principal:
- 86 testes aprovados.
- Nenhuma falha ou erro.
- JaCoCo: critérios de cobertura aprovados.

PostgreSQL:
- PostgresIntegracaoIT: 1 teste aprovado.
- CicloTokenPostgresIT: 1 teste aprovado.
- Banco utilizado: eventos2026_test.
- Migração e tabela sessao_refresh_token verificadas.

## Segurança

O banco armazena somente o hash do refresh token.

Um refresh token já utilizado não pode ser reutilizado.

A reutilização revoga toda a família.

A renovação possui expiração por inatividade e limite absoluto.

A revogação é preservada mesmo quando a operação retorna HTTP 401.

O logout impede novas renovações. Um access token já emitido permanece válido até sua expiração, pois não existe consulta de revogação em cada requisição protegida.

## Limitações

Não foi implementado um Authorization Server OAuth2 completo.

O controle de revogação imediata de access tokens não faz parte desta aula.

## Comandos de verificação

./mvnw clean verify
./mvnw -Dtest=PostgresIntegracaoIT test
./mvnw -Dtest=CicloTokenPostgresIT test

## Referência

Material da Aula 16 do professor Jefferson Arpasserini:
https://github.com/jeffersonarpasserini/suporteos2026/blob/main/docs/16aula/16aula.md

## Complemento da revisão

Decisão arquitetural:
docs/16aula/DECISAO_ARQUITETURAL.md

A revisão acrescenta testes para refresh token ausente ou vazio e para renovação de conta bloqueada, verificando o motivo CONTA_INATIVA no banco de testes.
