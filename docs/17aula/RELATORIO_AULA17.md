# Aula 17 — Auditoria e proteção da autenticação

**Projeto:** eventos2026
**Curso:** Sistemas de Informação
**Tema:** Auditoria, tentativas de autenticação e bloqueio temporário
**Branch:** aula-17

## 1. Objetivo

Implementar mecanismos para reduzir ataques de força bruta,
registrar eventos de segurança e permitir que administradores
consultem a trilha de auditoria da aplicação.

## 2. Funcionalidades implementadas

- Política configurável de tentativas de login.
- Bloqueio temporário de autenticação.
- Normalização do login e correlação por SHA-256.
- Persistência dos contadores no banco.
- Controle de concorrência com bloqueio pessimista.
- Auditoria de sucessos e falhas de login.
- Auditoria de refresh token e logout.
- Auditoria de alterações administrativas.
- Consulta paginada e filtrada de eventos.
- Restrição de acesso ao perfil ADMINISTRADOR.

## 3. Política de autenticação

| Parâmetro | Valor |
|---|---|
| Máximo de falhas | 5 |
| Janela de observação | 15 minutos |
| Bloqueio temporário | 15 minutos |

Esses valores foram escolhidos como ponto de partida para
o sistema de gestão de eventos, equilibrando a redução de
tentativas automatizadas e a possibilidade de recuperação
do acesso por usuários legítimos.

A política é configurável por variáveis de ambiente.

## 4. Linha do tempo

| Horário | Ocorrência | Resultado |
|---|---|---|
| 12:00 | Primeira falha | Contador 1 |
| 12:02 | Segunda falha | Contador 2 |
| 12:04 | Terceira falha | Contador 3 |
| 12:06 | Quarta falha | Contador 4 |
| 12:08 | Quinta falha | Bloqueio até 12:23 |
| 12:10 | Senha correta | Acesso recusado |
| 12:23 | Prazo atingido | Bloqueio encerrado |

A linha do tempo representa o comportamento esperado.

## 5. Banco de dados

A migração Liquibase 008 cria:

- protecao_autenticacao
- evento_seguranca
- índices para consultas de auditoria

Os dados de proteção possuem chave de correlação do login,
contador, início da janela e horário de desbloqueio.

Os eventos possuem tipo, data, identificadores numéricos
das contas envolvidas, hash de correlação quando necessário
e endereço de origem.

## 6. Transações e concorrência

O serviço utiliza inserção idempotente para criar o contador
e bloqueio pessimista ao atualizá-lo.

O teste concorrente executa duas falhas simultâneas após
três falhas iniciais. O resultado esperado é:

- cinco falhas registradas;
- um único evento de ativação do bloqueio;
- cinco eventos de login incorreto.

As falhas de autenticação são persistidas antes de devolver
a resposta HTTP 401.

As alterações administrativas e seus eventos de auditoria
participam da mesma transação.

## 7. Eventos de segurança

LOGIN_SUCESSO
LOGIN_FALHA
LOGIN_RECUSADO_BLOQUEIO
BLOQUEIO_TEMPORARIO_ATIVADO
CONTA_CRIADA
SENHA_ALTERADA
PERFIS_ALTERADOS
STATUS_ALTERADO
REFRESH_SUCESSO
REFRESH_FALHA
LOGOUT
LOGOUT_GLOBAL

Os eventos não devem armazenar senhas, access tokens,
refresh tokens nem o conteúdo completo das requisições.

## 8. Consulta administrativa

GET /api/auditoria-seguranca?page=0&size=20

Filtro por tipo:

GET /api/auditoria-seguranca?tipo=LOGIN_FALHA

Controles:

- Anônimo: HTTP 401.
- Operador: HTTP 403.
- Administrador: HTTP 200.
- Paginação inválida: HTTP 400.
- DTO público não expõe identificadorHash.

A autorização existe no SecurityConfig e no serviço
de consulta, com @PreAuthorize.

## 9. Matriz de ameaças

| Ameaça | Controle | Evidência | Risco residual |
|---|---|---|---|
| Força bruta contra um login | Cinco falhas e bloqueio | ProtecaoLoginApiTest | Bloqueio intencional por terceiro |
| Credential stuffing | Contador e auditoria | ProtecaoLoginApiTest | Ataques distribuídos |
| Password spraying | Auditoria de falhas | AuditoriaSegurancaApiTest | Ausência de limite global por origem |
| Enumeração de contas | Resposta HTTP 401 genérica | Testes HTTP de autenticação | Diferenças de tempo podem existir |
| Corrida no contador | Lock pessimista | ProtecaoAutenticacaoPostgresIT | Dependência do banco transacional |
| Acesso indevido à auditoria | ADMINISTRADOR | AuditoriaSegurancaApiTest | Comprometimento de credenciais administrativas |
| Reutilização de refresh token | Rotação e revogação | CicloTokenApiTest | Access token já emitido continua válido até expirar |
| Exposição de informações pessoais | Hash do login e DTO reduzido | Testes de domínio e API | Hash SHA-256 permite ataques de dicionário |

## 10. Riscos e melhorias futuras

- O bloqueio por login pode ser abusado para negar acesso
  a usuários legítimos.
- Não há limitação global por IP ou por rede para impedir
  tentativas distribuídas de password spraying.
- SHA-256 minimiza exposição do login, mas não garante
  anonimização. HMAC com chave separada seria uma melhoria.
- O endereço de origem vem da conexão HTTP. Em instalações
  com proxy reverso, será necessária configuração confiável.
- A auditoria no mesmo banco não garante não repúdio
  criptográfico ou proteção contra administradores do banco.
- Ainda é necessário definir retenção e descarte de eventos.
- É recomendável monitorar alertas, métricas e falhas de
  gravação da auditoria.

## 11. Evidências de testes

Validação realizada na branch aula-17:

- Maven clean verify: 104 testes aprovados.
- PostgreSQL: 4 testes aprovados.
- JaCoCo: cobertura aprovada.
- git diff --check: sem problemas.

Esses números são referentes à validação realizada durante
o desenvolvimento. A execução manual do Postman deve ser
registrada separadamente.

## 12. Conclusão

A aplicação passou a registrar eventos relevantes de
autenticação e administração, aplicar bloqueio temporário
a tentativas incorretas e oferecer consulta restrita
da auditoria.

A solução amplia a rastreabilidade e a proteção do projeto,
mantendo limitações conhecidas documentadas.
