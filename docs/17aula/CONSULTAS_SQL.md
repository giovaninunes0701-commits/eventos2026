# Aula 17 — Consultas de verificação

## Contadores de proteção

```sql
SELECT id, chave_login, falhas_consecutivas,
       janela_iniciada_em, bloqueada_ate
FROM protecao_autenticacao
ORDER BY id;
```

## Últimos eventos

```sql
SELECT id, tipo, ocorrido_em, ator_conta_id,
       alvo_conta_id, endereco_origem
FROM evento_seguranca
ORDER BY ocorrido_em DESC, id DESC
LIMIT 50;
```

## Falhas por origem

```sql
SELECT endereco_origem, COUNT(*) AS quantidade
FROM evento_seguranca
WHERE tipo = 'LOGIN_FALHA'
GROUP BY endereco_origem
ORDER BY quantidade DESC;
```

## Quantidade por tipo de evento

```sql
SELECT tipo, COUNT(*) AS quantidade
FROM evento_seguranca
GROUP BY tipo
ORDER BY quantidade DESC;
```

As consultas evitam exibir o hash de correlação
sem uma necessidade específica.
