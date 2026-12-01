# Aula 16 — Decisão arquitetural

## 1. Armazenamento do access token

O access token é um JWT assinado, enviado pelo cliente no cabeçalho Authorization: Bearer.

Para o laboratório, o Postman mantém o token em variável de ambiente local. Em uma aplicação web real, recomenda-se avaliar armazenamento temporário em memória para reduzir a exposição a scripts maliciosos.

## 2. Armazenamento do refresh token

O cliente recebe um token opaco, gerado com SecureRandom.

No laboratório, o Postman guarda esse valor em variável local. Para um cliente web em produção, cookies HttpOnly, Secure e SameSite são uma alternativa a ser implementada e avaliada.

No servidor, somente o hash SHA-256 é armazenado no PostgreSQL.

## 3. Duração dos tokens

Access token: 30 minutos.

Inatividade do refresh token: 30 minutos.

Duração absoluta da família: 8 horas.

Esses limites equilibram conveniência e redução do período de uso de credenciais comprometidas.

A renovação atualiza a atividade da sessão, mas não aumenta o limite absoluto da família.

## 4. O que acontece depois do logout?

O refresh token deixa de permitir novas renovações.

O access token JWT já emitido continua válido até seu prazo de expiração, pois a API não consulta uma lista de revogação em cada requisição.

Uma revogação imediata exigiria estado adicional, como uma denylist por sid ou jti, com custo de consulta e armazenamento.

## 5. Qual ameaça a rotação reduz?

A rotação dificulta a reutilização de refresh tokens roubados.

Quando um token utilizado anteriormente é apresentado novamente, toda a família é revogada, impedindo novas renovações com os tokens sucessores.

## 6. Como funciona a concorrência?

O repositório utiliza bloqueio pessimista de escrita no registro do refresh token.

Duas renovações simultâneas não devem conseguir utilizar legitimamente a mesma geração.

A primeira pode realizar a rotação. A segunda encontra o token já utilizado e provoca a revogação da família.

## Linha do tempo ilustrativa

08:00 — Login: R1 é emitido. Limite absoluto: 16:00.

08:20 — Renovação: R1 é utilizado e R2 é emitido.

08:40 — Renovação: R2 é utilizado e R3 é emitido.

08:45 — Reutilização de R1: família revogada, inclusive R3.

08:46 — R3 não pode renovar. É necessário novo login.

Os horários são ilustrativos, demonstrando rotação e reutilização, não registros reais de execução.

## Consultar evidências no banco

Consulta para o PostgreSQL de testes:

```sql
SELECT
    familia_id,
    criada_em,
    utilizada_em,
    revogada_em,
    motivo_revogacao
FROM sessao_refresh_token
ORDER BY criada_em DESC
LIMIT 20;
```

A consulta não exibe o hash do token.

## Limitação e extensão

A verificação de concorrência está implementada por bloqueio pessimista. Um teste automatizado específico com duas transações simultâneas permanece como extensão opcional.

A execução manual completa da coleção Postman deve ser registrada separadamente, caso solicitada pelo professor.
