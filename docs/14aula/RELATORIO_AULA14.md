# Aula 14 — Autorização, perfis e controle de acesso

**Projeto:** Eventos 2026
**Tecnologias:** Java 21, Spring Boot, Spring Security, JWT, JPA, PostgreSQL e Postman.
**Escopo:** perfis `OPERADOR` e `ADMINISTRADOR`.

## Matriz de autorização

| Operação | Sem token | OPERADOR | ADMINISTRADOR |
|---|---|---|---|
| Login `/api/autenticacao/login` | Permitido | Permitido | Permitido |
| Health e documentação pública | Permitido | Permitido | Permitido |
| Consultar a própria conta `GET /api/contas-acesso/me` | 401 | 200 | 200 |
| Consultas e operações gerais da API | 401 | Permitido | Permitido |
| Criar conta `POST /api/contas-acesso` | 401 | 403 | 201 (dados válidos) |
| Alterar perfis `PUT /api/contas-acesso/{id}/perfis` | 401 | 403 | 200 |
| Alterar status `PUT /api/contas-acesso/{id}/status` | 401 | 403 | 200 |
| Excluir recursos `DELETE /api/**` | 401 | 403 | Permitido (sujeito às regras de negócio) |
| Bloquear a própria conta administrativa | 401 | 403 | Negado por regra de negócio |

> A matriz mostra permissões de acesso. Validações de dados e conflitos de negócio podem produzir respostas 400, 404 ou 409 em operações autorizadas.

## Justificativa das decisões (300 a 500 palavras)

Na Aula 14, o objetivo foi separar a autenticação da autorização dentro do projeto Eventos 2026. A autenticação responde quem está tentando acessar a aplicação, enquanto a autorização define quais operações essa pessoa pode executar. Essa separação foi necessária porque não basta possuir um login válido para ter acesso a todas as funcionalidades do sistema. A aplicação precisa diferenciar as ações cotidianas das tarefas administrativas.

Foram utilizados dois perfis: OPERADOR e ADMINISTRADOR. O OPERADOR pode trabalhar nas rotas normais da API, mas não deve cadastrar outras contas, alterar perfis ou bloquear usuários. Essas decisões ficaram reservadas ao ADMINISTRADOR, pois afetam diretamente a segurança dos demais participantes. O princípio aplicado foi o do menor privilégio: cada conta recebe apenas as permissões necessárias às suas responsabilidades.

Após o login, o servidor emite um JWT com o claim `perfis`. O Spring Security transforma esses valores em authorities com o prefixo `ROLE_`, permitindo utilizar regras como `hasRole("ADMINISTRADOR")`. Os perfis são obtidos da autenticação processada no servidor; o cliente não pode escolher livremente suas permissões no corpo de uma requisição. A política também é aplicada na cadeia HTTP e em métodos de serviço, usando `@PreAuthorize`, para evitar que uma operação administrativa seja executada por caminhos não previstos.

Outra decisão importante foi a criação controlada do primeiro administrador. Como o cadastro comum de contas exige permissão administrativa, foi necessário um processo inicial que utiliza configurações externas. Depois de criar a conta, a opção `INITIAL_ADMIN_ENABLED` deve permanecer desativada. A senha e a chave JWT ficam fora do versionamento, evitando que segredos sejam publicados junto com o código no GitHub.

Na administração de contas, foram incluídas restrições para impedir que um administrador bloqueie a própria conta ou remova o último administrador ativo. Essas regras ajudam a evitar que o sistema fique sem alguém autorizado a gerenciá-lo. O projeto também utiliza transações para as alterações e carrega os relacionamentos necessários ao construir as respostas, evitando problemas de acesso tardio aos dados do JPA.

A implementação foi verificada com testes automatizados e requisições no Postman. Os cenários demonstraram que requisições sem token recebem 401, operadores sem permissão recebem 403 e administradores podem executar operações autorizadas. Também foi observado que uma conta bloqueada não consegue iniciar uma nova sessão de login e volta a autenticar após ser reativada. Como limitação, o JWT emitido anteriormente continua contendo os perfis originais até expirar; não foi implementada revogação imediata, trilha de auditoria persistente nem controle de permissões dinâmicas.

## Diagrama de sequência — Login e emissão de JWT

```mermaid
sequenceDiagram
    autonumber
    actor Usuario
    participant Postman
    participant API as AutenticacaoController
    participant Servico as AutenticacaoService
    participant BD as PostgreSQL
    participant JWT as TokenService
    Usuario->>Postman: Informa login e senha
    Postman->>API: POST /api/autenticacao/login
    API->>Servico: autenticar(login, senha)
    Servico->>BD: Buscar conta, senha hash, status e perfis
    BD-->>Servico: Dados da conta
    alt Credenciais válidas e conta ativa
        Servico->>JWT: emitir(authentication)
        JWT-->>Servico: JWT com claim perfis
        Servico-->>API: TokenAcesso
        API-->>Postman: 200 + accessToken
    else Credenciais inválidas ou conta bloqueada
        Servico-->>API: Falha de autenticação
        API-->>Postman: 401
    end
```

## Diagrama de sequência — Autorização da operação administrativa

```mermaid
sequenceDiagram
    autonumber
    actor Usuario
    participant Postman
    participant Filtro as Spring Security
    participant Controller as ContaAcessoController
    participant Service as ContaAcessoService
    participant BD as PostgreSQL
    Usuario->>Postman: Solicita mudança de perfil
    Postman->>Filtro: PUT /api/contas-acesso/2/perfis + Bearer JWT
    Filtro->>Filtro: Valida assinatura, expiração e claim perfis
    alt Sem token ou token inválido
        Filtro-->>Postman: 401 Unauthorized
    else Token válido sem ROLE_ADMINISTRADOR
        Filtro-->>Postman: 403 Forbidden
    else Token válido com ROLE_ADMINISTRADOR
        Filtro->>Controller: Encaminha requisição
        Controller->>Service: alterarPerfis(id, perfis)
        Service->>Service: Verifica regras de segurança
        Service->>BD: Persiste perfis
        BD-->>Service: Alteração registrada
        Service-->>Controller: Conta atualizada
        Controller-->>Postman: 200 OK
    end
```

## Evidências registradas

- `./mvnw test`: **68 testes executados, 0 falhas, 0 erros**, `BUILD SUCCESS` (28/11/2026).
- Login de ADMINISTRADOR e OPERADOR: **200 OK**.
- Consulta protegida sem token: **401 Unauthorized**.
- Tentativa de OPERADOR criar conta: **403 Forbidden**.
- ADMINISTRADOR cria conta de OPERADOR: **201 Created**.
- ADMINISTRADOR concede e remove perfil: **200 OK**.
- ADMINISTRADOR bloqueia a conta: **200 OK**; login bloqueado: **401 Unauthorized**.
- ADMINISTRADOR reativa a conta: **200 OK**; login restabelecido: **200 OK**.
- Autoproteção do ADMINISTRADOR e teste de último administrador: implementação prevista na lógica; **não marcados como testes manuais concluídos**.

## Limitações e cuidados finais

A alteração de perfis não modifica tokens já emitidos. O projeto não implementa revogação imediata de JWT, refresh token, trilha de auditoria persistente ou gerenciamento dinâmico de permissões. O provisionamento inicial deve permanecer desligado após criar o primeiro administrador. Jamais versionar `.env`, senhas reais ou access tokens. Antes de publicar, revisar o diff e a documentação OpenAPI.

## Referência da atividade

Material da Aula 14 do repositório `jeffersonarpasserini/suporteos2026`, seção `docs/14aula/14aula.md`.
