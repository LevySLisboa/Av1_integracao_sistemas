<div align="center">

# 📝 Sistema de Provas

**Solução integrada: API de provas + serviço de notificações e auditoria + front-end React, com integração externa (BrasilAPI)**

![Java](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4-6DB33F?logo=springboot&logoColor=white)
![JWT](https://img.shields.io/badge/Auth-JWT%20%2B%20refresh-000000?logo=jsonwebtokens&logoColor=white)
![Kafka](https://img.shields.io/badge/Apache%20Kafka-eventos-231F20?logo=apachekafka&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1?logo=postgresql&logoColor=white)
![React](https://img.shields.io/badge/React-19-61DAFB?logo=react&logoColor=black)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

Projeto Final AV3 · Técnicas de Integração de Sistemas · UNIFOR

| Componente | Link |
|---|---|
| 🖥 Front-end | https://frontend-q3ff.onrender.com |
| ☕ API de Provas | https://api-kjea.onrender.com |
| 🔔 Serviço de Notificações | https://av1-integracao-sistemas.onrender.com |
| 📂 Repositório | https://github.com/LevySLisboa/Av1_integracao_sistemas/tree/feature/av3 |

> No plano gratuito do Render as instâncias dormem: a primeira chamada pode levar ~1 min. Veja [Aquecimento](#-aquecimento-antes-da-demonstração).

</div>

---

## 📑 Sumário
1. [Descrição técnica e arquitetura](#1--descrição-técnica-e-arquitetura)
2. [Ferramentas e tecnologias](#2--ferramentas-e-tecnologias)
3. [Execução e implantação](#3--execução-e-implantação)
4. [Endpoints e fluxos de integração](#4--endpoints-e-fluxos-de-integração)
5. [Segurança](#5--segurança)
6. [Informações para a avaliação](#6--informações-para-a-avaliação)

---

## 1. 🏗 Descrição técnica e arquitetura

O sistema gerencia **alunos, professores e provas**, com três perfis (admin, professor e aluno). Quando uma prova é criada ou a nota muda, **outro sistema** (o serviço de notificações) avisa o aluno e registra a trilha de auditoria. A API também integra um **sistema externo** (BrasilAPI) para cruzar a data da prova com os feriados nacionais.

```mermaid
flowchart LR
    F["🖥 Front-end<br/>React + Mantine"] -- "REST + JWT" --> A["☕ API de Provas :8080<br/>emite o JWT"]
    F -- "REST + o mesmo JWT" --> N["🔔 Serviço de Notificações :8082<br/>valida o JWT"]
    A -- "eventos de domínio<br/>HTTP + chave interna | Kafka" --> N
    A -- "REST: feriados e CEP" --> B["🌎 BrasilAPI (externa)"]
    A --- D1[("PostgreSQL<br/>banco: provas")]
    N --- D2[("PostgreSQL<br/>banco: notificacoes")]
```

| Sistema | Tipo | Responsabilidade |
|---|---|---|
| **API de Provas** (`backend/`) | próprio | Domínio (alunos, professores, provas, usuários). Autentica e **emite o JWT**. Chama a BrasilAPI. **Publica** eventos de domínio. |
| **Serviço de Notificações e Auditoria** (`notificacoes-service/`) | próprio | **Recebe** os eventos, guarda a auditoria e cria as notificações dos alunos. Só **valida** o JWT. Banco e API próprios. |
| **Front-end** (`frontend/`) | próprio | Login e painéis por perfil. Consome os dois serviços com o mesmo token. |
| **BrasilAPI** | externo | Feriados nacionais e consulta de CEP. |

**Cada serviço é dono dos seus dados:** não há acesso ao banco do outro. Eles só se comunicam por API e por eventos. O serviço de notificações identifica o destinatário pelo próprio evento (`ALUNO:matrícula`), sem consultar a tabela de usuários da API.

### Padrões de comunicação

| Canal | Entre quem | Proteção |
|---|---|---|
| **REST/JSON + JWT** | front ↔ API e front ↔ serviço | `Authorization: Bearer`; perfil na claim `papel`; CORS por lista de origens |
| **Webhook HTTP autenticado** | API → serviço (usado no deploy) | Header `X-Internal-Key` (tempo constante); 4 tentativas com espera; HTTPS |
| **Eventos no Kafka** | API → serviço (usado no Docker Compose) | Produtor `acks=all` + idempotência; consumidores idempotentes; tópico DLT |
| **REST externo** | API → BrasilAPI | Timeouts; falha vira `502`; dado externo nunca sobrescreve o local |

O canal entre os dois serviços é escolhido por configuração (`EVENTOS_TRANSPORTE=http|kafka|none`) **sem mudar as regras de negócio**. O plano gratuito do Render não executa um broker, então **online** usamos HTTP e o **Kafka** é demonstrado no Docker Compose.

<div align="center">

| Login | Admin |
|:---:|:---:|
| <img src="docs/img/login.png" width="330"> | <img src="docs/img/admin.png" width="560"> |
| **Professor** | **Aluno** |
| <img src="docs/img/professor.png" width="560"> | <img src="docs/img/aluno.png" width="560"> |
| **Notificações do aluno** | **Auditoria (admin)** |
| <img src="docs/img/sino.png" width="460"> | <img src="docs/img/auditoria.png" width="560"> |

</div>

---

## 2. 🧰 Ferramentas e tecnologias

| Camada | Ferramentas |
|---|---|
| Back-end (2 serviços) | Java 17, Spring Boot 4, Spring Security (resource server, JWT/Nimbus), Spring Data JPA/Hibernate, Bean Validation, RestClient |
| Mensageria | Apache Kafka (modo KRaft), Spring Kafka; alternativa por HTTP autenticado |
| Dados | PostgreSQL (um banco por serviço) |
| Front-end | React 19, Vite, Mantine 9 |
| Infraestrutura | Docker, Docker Compose, Render, GitHub |
| Integração externa | BrasilAPI (feriados e CEP) |

---

## 3. 🚀 Execução e implantação

### Opção A: Docker Compose (um comando)

Precisa só do Docker. Sobe banco, Kafka, API, serviço de notificações e front.

```bash
cp .env.example .env        # edite POSTGRES_PASSWORD, JWT_SECRET, INTERNAL_API_KEY e os SEED_*
docker compose up --build
```

| Serviço | Endereço |
|---|---|
| Front-end | http://localhost:5173 |
| API de Provas | http://localhost:8080 |
| Serviço de Notificações | http://localhost:8082 (`/saude`) |
| Kafka UI (opcional) | `docker compose --profile ui up` → http://localhost:8081 |

Gere os segredos com `openssl rand -hex 32` (JWT) e `openssl rand -hex 24` (chave interna). O script em `docker/initdb` cria o banco `notificacoes` na primeira subida (para refazer: `docker compose down -v`).

### Opção B: manual (3 processos)

**Pré-requisitos:** Java 17+, PostgreSQL e Node 18+.

```bash
createdb crud_av2 && createdb notificacoes

# 1) API de Provas  (http://localhost:8080)
cd backend && cp .env.example .env              # preencha; EVENTOS_TRANSPORTE=http
./mvnw spring-boot:run

# 2) Serviço de Notificações  (http://localhost:8082)
cd ../notificacoes-service && cp .env.example .env   # JWT_SECRET e INTERNAL_API_KEY IGUAIS aos da API
./mvnw spring-boot:run

# 3) Front-end  (http://localhost:5173)
cd ../frontend && npm install && cp .env.example .env && npm run dev
```

Sem o serviço de notificações no ar, a API continua funcionando (os eventos são tentados de novo e depois descartados com um aviso no log).

### Variáveis de ambiente

**API de Provas** (`backend/.env`)

| Variável | Descrição |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASS` | PostgreSQL |
| `JWT_SECRET` | **Obrigatória.** ≥ 32 caracteres. O mesmo valor no serviço de notificações |
| `CORS_ORIGINS` | Origem do front (sem barra no final) |
| `EVENTOS_TRANSPORTE` | `none` (padrão) \| `http` \| `kafka` |
| `EVENTOS_HTTP_URL`, `INTERNAL_API_KEY` | Destino e chave (≥ 16 caracteres) do canal HTTP |
| `KAFKA_BOOTSTRAP_SERVERS` | Só se `kafka` |
| `SEED_ADMIN_EMAIL/PASSWORD`, `SEED_PROFESSOR_EMAIL`, `SEED_ALUNO_EMAIL`, `SEED_USER_PASSWORD` | Contas iniciais (senhas ≥ 10 caracteres) |

**Serviço de Notificações** (`notificacoes-service/.env`)

| Variável | Descrição |
|---|---|
| `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASS` | Banco próprio |
| `JWT_SECRET` | **O mesmo** da API (este serviço só valida) |
| `INTERNAL_API_KEY` | **A mesma** da API |
| `CORS_ORIGINS` | Origem do front |
| `KAFKA_ENABLED`, `KAFKA_BOOTSTRAP_SERVERS` | Consumidor Kafka (opcional) |

**Front-end** (`frontend/.env`): `VITE_API_URL` e `VITE_NOTIFICACOES_URL` (lidas **na hora do build**).

### ☁️ Implantação no Render

Ordem sugerida: banco → API → serviço → front → ajustar o CORS.

| # | Componente | Tipo | Configuração |
|---|---|---|---|
| 1 | PostgreSQL | Banco gerenciado (Free) | Copie host, banco, usuário e senha |
| 2 | API de Provas | Web Service, Docker | Root Directory `backend`, Dockerfile Path `./DockerFile` |
| 3 | Serviço de Notificações | Web Service, Docker | Root Directory `notificacoes-service`, Dockerfile Path `./Dockerfile` |
| 4 | Front-end | Static Site | Root Directory `frontend`, Build `npm install && npm run build`, Publish `dist` |

**Variáveis no Render**

| Componente | Variáveis |
|---|---|
| API | `DATABASE_*`, `JWT_SECRET`, `CORS_ORIGINS=<url do front>`, `EVENTOS_TRANSPORTE=http`, `EVENTOS_HTTP_URL=<url do serviço>`, `INTERNAL_API_KEY`, `SEED_*` |
| Serviço | `DATABASE_*` (o mesmo banco: as tabelas do serviço começam com `svc_`), `JWT_SECRET` (igual), `INTERNAL_API_KEY` (igual), `CORS_ORIGINS=<url do front>` |
| Front | `VITE_API_URL=<url da API>`, `VITE_NOTIFICACOES_URL=<url do serviço>` |

`DATABASE_URL` tem o formato `jdbc:postgresql://HOST:5432/BANCO` (use o host interno). Depois de criar o front, volte à API e ao serviço e preencha `CORS_ORIGINS` com o link dele.

> ⚠️ O PostgreSQL gratuito do Render expira 30 dias após a criação. No Render gratuito, os dois serviços compartilham **o mesmo servidor de banco** (cada um usa as suas tabelas); no Compose cada um tem o seu banco.

#### 🔥 Aquecimento antes da demonstração
As instâncias gratuitas dormem. Antes de apresentar, abra `https://SEU-NOTIFICACOES.onrender.com/saude` e a API, e espere responderem.

---

## 4. 🔌 Endpoints e fluxos de integração

### API de Provas (`:8080`)

| Método | Rota | Acesso |
|---|---|---|
| POST | `/auth/login`, `/auth/refresh`, `/auth/logout` | pública |
| GET | `/auth/me` | autenticado |
| POST | `/auth/alterar-senha` | autenticado |
| GET/POST/DELETE | `/usuarios` | ADMIN |
| CRUD | `/alunos`, `/professor`, `/provas` | por perfil (tabela abaixo) |
| GET | `/integracao/provas/{id}/calendario` | ADMIN, PROFESSOR (dele), ALUNO (dele) |
| GET | `/integracao/alunos/{matricula}/localizacao?cep=` | ADMIN, PROFESSOR |

### Serviço de Notificações (`:8082`)

| Método | Rota | Acesso |
|---|---|---|
| GET | `/saude` | pública |
| POST | `/interno/eventos` | header `X-Internal-Key` (serviço-a-serviço) |
| GET | `/notificacoes` | autenticado (só as do próprio usuário) |
| POST | `/notificacoes/{id}/lida`, `/notificacoes/lidas` | autenticado |
| GET | `/auditoria?limite=200&tipo=PROVA_ATUALIZADA&pagina=0` | ADMIN (`tipo` e `pagina` opcionais) |

A listagem de auditoria retorna um array de eventos. A primeira página é `pagina=0`. O cabeçalho `X-Has-Next-Page` indica se há mais resultados para o filtro aplicado.

### Permissões (API)

| Recurso | ADMIN | PROFESSOR | ALUNO |
|---|:---:|:---:|:---:|
| `GET /alunos` | ✅ completo | ✅ resumo | ❌ 403 |
| `GET /alunos/{matrícula}` | ✅ | ✅ resumo | ✅ só o próprio |
| `POST/PUT/DELETE /alunos`, `/professor`, `/usuarios` | ✅ | ❌ 403 | ❌ 403 |
| `GET /provas` | ✅ todas | ✅ só as dele | ✅ só as dele |
| `POST/PUT/DELETE /provas` | ✅ | ✅ só as dele | ❌ 403 |
| `GET /auditoria` (serviço) | ✅ | ❌ 403 | ❌ 403 |

### Fluxo A: login (JWT)

```mermaid
sequenceDiagram
    autonumber
    participant C as Front
    participant A as API de Provas
    participant N as Serviço de Notificações
    C->>A: POST /auth/login {email, senha}
    A-->>C: accessToken (JWT, 15 min) + refreshToken
    C->>A: GET /provas (Bearer accessToken)
    A-->>C: 200 / 403
    C->>N: GET /notificacoes (o MESMO accessToken)
    N->>N: valida assinatura, emissor e validade; lê papel e matrícula
    N-->>C: 200
    Note over C,A: o access token expira
    C->>A: POST /auth/refresh {refreshToken}
    A-->>C: novo par de tokens (o refresh antigo é revogado)
```

### Fluxo B: nota lançada vira notificação (integração entre os sistemas próprios)

```mermaid
sequenceDiagram
    autonumber
    participant P as Professor (front)
    participant A as API de Provas
    participant N as Serviço de Notificações
    participant L as Aluno (front)
    P->>A: PUT /provas/{id} (nota 9,5 → 6,0)
    A->>A: salva a prova
    A-)N: evento PROVA_ATUALIZADA (HTTP + X-Internal-Key, ou Kafka)
    N->>N: audita (idempotente por eventoId) e cria a notificação ALUNO:matrícula
    L->>N: GET /notificacoes (Bearer)
    N-->>L: "Sua nota em Segurança agora é 6"
```

**Evento** (JSON plano, todos os valores são texto; sem senha, token, CPF ou salário):

| Campo | Descrição |
|---|---|
| `eventoId`, `tipo`, `ocorridoEm`, `ator`, `atorPapel`, `resumo` | Comuns a todos os eventos |
| `provaId`, `disciplina`, `av`, `nota`, `notaAnterior`, `turma`, `dataAplicacao` | Eventos de prova |
| `alunoMatricula`, `alunoNome`, `professorMatricula`, `professorNome` | Eventos de prova |

Tipos: `PROVA_CRIADA`, `PROVA_ATUALIZADA`, `PROVA_EXCLUIDA`, `LOGIN_SUCESSO`, `LOGIN_FALHA`, `CONTA_BLOQUEADA`, `SENHA_ALTERADA`. No Kafka: tópicos `provas.eventos` e `auth.eventos` (+ `.DLT`).

### Fluxo C: integração externa

`GET /integracao/provas/{id}/calendario` → a API consulta `https://brasilapi.com.br/api/feriados/v1/{ano}` e combina com a data da prova: avisa se cai em **feriado nacional** ou **fim de semana** e lista os próximos feriados. `GET /integracao/alunos/{matricula}/localizacao?cep=` junta o aluno ao endereço de `/cep/v2/{cep}`.

### Exemplo (curl)

```bash
API=http://localhost:8080; NOT=http://localhost:8082
# login
curl -s -X POST $API/auth/login -H "Content-Type: application/json" -d '{"email":"admin@exemplo.com","senha":"SUA_SENHA"}'
TOKEN=cole_o_accessToken_aqui
curl -s $API/provas -H "Authorization: Bearer $TOKEN"
curl -s $NOT/auditoria -H "Authorization: Bearer $TOKEN"        # o mesmo token vale no outro serviço
# entrada de evento (serviço-a-serviço)
curl -s -X POST $NOT/interno/eventos -H "X-Internal-Key: SUA_CHAVE" -H "Content-Type: application/json" \
  -d '{"eventoId":"t1","tipo":"LOGIN_SUCESSO","ocorridoEm":"2026-11-23T10:00:00Z","ator":"x@x.com","resumo":"teste"}'
```

Script completo do fluxo JWT: [`backend/docs/exemplos-curl.sh`](backend/docs/exemplos-curl.sh). Erros seguem `{"timestamp","status","erro","mensagem"}` (400, 401, 403, 404, 409, 429, 502, 503).

---

## 5. 🔐 Segurança

| Tema | Como |
|---|---|
| Senhas | BCrypt (custo 12); mínimo de 10 caracteres; trocar a senha exige a atual e revoga as sessões |
| JWT | HS256, validade de 15 min, emissor conferido. A API **emite**; o serviço só **valida** |
| Refresh token | 256 bits aleatórios, só o hash no banco, **rotação** a cada uso, revogação no logout, detecção de reuso |
| Entre os serviços | `X-Internal-Key` comparada em tempo constante; sem acesso ao banco do outro |
| Força bruta | 5 senhas erradas bloqueiam a conta por 15 min; 10 req/min por IP no login |
| Navegador | CORS por lista de origens; sem cookie de autenticação (sem CSRF); dados sensíveis ocultos por perfil |
| Consistência | `eventoId` único: consumidores **idempotentes**; mensagens com defeito vão para `.DLT` |
| Transporte | HTTPS nos serviços publicados; validação de entrada; eventos sem dados sensíveis |

**Limitações assumidas:** o segredo do JWT é **compartilhado** entre os serviços (a evolução é RS256: o serviço guardaria só a chave pública); o evento é publicado depois de salvar no banco, então não há *outbox* (um evento pode se perder se a API cair nesse intervalo); o access token continua válido até expirar mesmo após o logout; a entrega por HTTP é "melhor esforço" com 4 tentativas.

---

## 6. 📋 Informações para a avaliação

### Requisitos da AV3 e onde são atendidos

| Requisito | Como é atendido | Onde |
|---|---|---|
| ≥ 2 sistemas próprios integrados | API de Provas + Serviço de Notificações (+ front consumindo os dois), cada um com banco próprio | [1](#1--descrição-técnica-e-arquitetura), [Fluxo B](#fluxo-b-nota-lançada-vira-notificação-integração-entre-os-sistemas-próprios) |
| ≥ 1 sistema externo | BrasilAPI (feriados e CEP) | [Fluxo C](#fluxo-c-integração-externa) |
| Padrão de comunicação adequado | REST/JSON + JWT; webhook autenticado; eventos Kafka | [Padrões](#padrões-de-comunicação) |
| Troca de dados consistente e segura | JWT nos dois serviços, chave interna, CORS, HTTPS, idempotência, DLT | [5](#5--segurança) |
| Autenticação | Email e senha → JWT + refresh rotativo | [Fluxo A](#fluxo-a-login-jwt) |
| Controle de acesso | Perfis e posse (401/403) | [Permissões](#permissões-api) |
| Repositório público no GitHub | `https://github.com/SEU_USUARIO/SEU_REPO` | topo |
| Commits equilibrados | Cada integrante na sua frente (tabela abaixo) | [Equipe](#-equipe-e-histórico) |
| Deploy externo | Render: banco, API, serviço e front | [3](#-implantação-no-render) |
| README técnico | Este arquivo | — |

### Contas de demonstração
Não há usuário fixo no código: as contas nascem das variáveis `SEED_*` (admin, professor e aluno). As credenciais da demonstração serão informadas ao professor por canal privado.

### Roteiro de demonstração
1. Mostrar a arquitetura (seção 1) e os três sistemas.
2. Entrar como **admin**: cadastro de alunos, professores e provas.
3. Entrar como **professor**: criar uma prova para um aluno e depois alterar a nota.
4. Entrar como **aluno**: o sino 🔔 mostra "Nova prova" e "Nota atualizada" (vindas do serviço de notificações).
5. Voltar ao **admin** → aba **Auditoria**: os eventos aparecem, inclusive a mudança de nota.
6. Abrir o **calendário** de uma prova (BrasilAPI).
7. Mostrar o **403**: o aluno não lista todos os alunos.
8. No Compose, mostrar os eventos passando no Kafka (`docker compose --profile ui up`).

### 👥 Equipe e histórico

| Frente | Responsabilidades | Integrante |
|---|---|---|
| A: API de Provas e autenticação | Perfis, JWT, troca de senha, BrasilAPI, publicação de eventos | Nome 1 |
| B: Serviço de Notificações e infraestrutura | Consumidores, entrada HTTP/Kafka, Docker Compose, deploy | Nome 2 |
| C: Front-end e documentação | Painéis por perfil, README, relatório e apresentação | Nome 3 |

Uma branch por frente (`feat/api-jwt`, `feat/servico-notificacoes`, `feat/front-areas`) com pull requests para a principal; cada integrante comita com a própria conta.

### 🗂 Estrutura

```
├── docker-compose.yml          banco + Kafka + API + serviço + front
├── docker/initdb/              cria o banco do serviço de notificações
├── backend/                    API de Provas (Spring Boot)
├── notificacoes-service/       Serviço de Notificações e Auditoria (Spring Boot)
├── frontend/                   React + Mantine
└── docs/img/                   prints
```

### 🛣 Próximos passos
Recuperar senha por email; paginação no servidor; RS256 no lugar do segredo compartilhado; *outbox* transacional; testes de integração e CI; dashboard para o admin.
