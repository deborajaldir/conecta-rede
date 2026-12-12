# ⚡ ConectaRede | Plataforma de Gestão de Solicitações de Acesso à Rede Elétrica

Sistema full stack desenvolvido para gerenciar o ciclo de vida de solicitações de acesso à rede elétrica (conexões residenciais, comerciais, industriais e de geração distribuída), aplicando validação rigorosa de dados, regras de enquadramento técnico por modalidade e controle determinístico de estados.

## 🎯 Visão Geral e Domínio

No setor elétrico, o processo de solicitação de acesso à rede exige rastreabilidade, consistência de dados cadastrais e validação técnica conforme a carga solicitada e o perfil da unidade consumidora ou geradora. O **ConectaRede** modela esse fluxo de ponta a ponta:

1. **Registro e Validação:** Cadastro de solicitantes e unidades consumidoras/geradoras com validação de entrada na camada de borda.

2. **Avaliação Técnica Automatizada:** Enquadramento automático da solicitação conforme o tipo de conexão e potência instalada (`kW`), indicando requisitos de análise de rede ou viabilidade.

3. **Máquina de Estados Auditável:** Controle estrito do fluxo operacional (`RECEBIDA` → `EM_ANALISE` → `APROVADA` ou `REJEITADA` → `CONCLUIDA`), impedindo transições inconsistentes.

## 🛠️ Stack Tecnológica

* **Back-end:** Java 17, Spring Boot 3, Spring Web, Spring Data JPA (Hibernate), Bean Validation, Lombok

* **Banco de Dados:** PostgreSQL 16 (modelagem relacional normalizada)

* **Front-end:** React 18, Vite, JavaScript (ES6+), CSS3

* **Qualidade e Testes:** JUnit 5, Mockito (testes unitários de regras de negócio e prevenção de regressões)

* **Infraestrutura e DevOps:** Docker, Docker Compose, Nginx

## 🧩 Padrões de Projeto Aplicados (GoF)

Para manter o código desacoplado, extensível e aderente aos princípios **SOLID**, foram aplicados dois padrões de projeto comportamentais do catálogo GoF (*Gang of Four*) a problemas reais do domínio:

### 1. Strategy (`com.conectarede.backend.pattern.strategy`)

* **Qual problema resolve:** Cada tipo de acesso à rede elétrica (`RESIDENCIAL`, `COMERCIAL`, `INDUSTRIAL` e `GERACAO_DISTRIBUIDA`) exige uma regra técnica própria para avaliar a potência solicitada (`kW`). Concentrar essas regras em blocos `if/else` ou `switch` dentro do serviço geraria alto acoplamento e obrigaria a modificar a classe principal sempre que uma nova modalidade fosse criada (violando o princípio *Open/Closed*).

* **Como foi utilizado no código:** Foi definida a interface `RegraAcessoStrategy` e criada uma classe especialista para cada tipo de conexão (`RegraResidencialStrategy`, `RegraComercialStrategy`, `RegraIndustrialStrategy` e `RegraGeracaoDistribuidaStrategy`). O Spring injeta todas as implementações como `List<RegraAcessoStrategy>` no `SolicitacaoService`, que monta um `Map<TipoAcesso, RegraAcessoStrategy>` a partir do `getTipoAcesso()` de cada uma e seleciona a regra correspondente em tempo de execução, sem estruturas condicionais.

### 2. State (`com.conectarede.backend.pattern.state`)

* **Qual problema resolve:** O ciclo de vida de uma solicitação segue um fluxo rigoroso (`RECEBIDA` → `EM_ANALISE` → `APROVADA` ou `REJEITADA` → `CONCLUIDA`). Permitir alterações arbitrárias de status (como concluir uma solicitação recém-aberta ou reativar uma solicitação já rejeitada) comprometeria a integridade operacional do processo.

* **Como foi utilizado no código:** O componente `GerenciadorEstadoSolicitacao` encapsula a máquina de estados e mapeia explicitamente quais transições são válidas a partir de cada estado atual. Sempre que uma atualização de status é solicitada via endpoint `PATCH`, o gerenciador valida a transição e bloqueia movimentos não permitidos lançando uma exceção de negócio tratada globalmente (`HTTP 400 Bad Request`).

## 🏗️ Arquitetura e Fluxo de Dados

A aplicação está organizada em um monorepo (`backend/` e `frontend/`) seguindo os princípios de **arquitetura em camadas** e separação de responsabilidades:

```
┌───────────────────┐      HTTP / REST (JSON)      ┌──────────────────────────┐      JPA / Hibernate      ┌────────────────┐
│  Frontend (React) │ ───────────────────────────▶ │   API (Spring Boot 3)    │ ────────────────────────▶ │  PostgreSQL 16 │
└───────────────────┘                              └──────────────────────────┘                           └────────────────┘
                                                                │
                                                   ┌────────────┴────────────┐
                                                   ▼                         ▼
                                          [Strategy Pattern]         [State Pattern]
                                        Regras por Tipo/Potência   Fluxo de Transições

```

* **Acesso aos dados:** O front-end interage exclusivamente com a API REST (`GET`, `POST`, `PATCH`) e nunca acessa o banco diretamente. A porta do PostgreSQL (`5433`) é exposta ao host apenas para facilitar a inspeção local em ambiente de desenvolvimento.

* **Carga Inicial (Seed):** Na inicialização (`@PostConstruct`), caso a base esteja vazia, o sistema popula registros iniciais para facilitar a inspeção imediata do fluxo.

* **Tratamento Global de Exceções:** Erros de validação de payload, recursos inexistentes ou transições inválidas de estado são interceptados por um `@RestControllerAdvice`, retornando respostas HTTP padronizadas (`400 Bad Request`, `404 Not Found`) com mensagens claras para o cliente.

## 🔌 Endpoints Principais da API

| Método | Endpoint | Descrição | 
| ----- | ----- | ----- | 
| `GET` | `/api/solicitacoes` | Lista todas as solicitações cadastradas com dados do solicitante e resultado técnico. | 
| `GET` | `/api/solicitacoes/{id}` | Consulta os detalhes completos de uma solicitação específica. | 
| `POST` | `/api/solicitacoes` | Valida os dados, aplica a regra técnica (`Strategy`) e cria uma solicitação em estado `RECEBIDA`. | 
| `PATCH` | `/api/solicitacoes/{id}/status` | Valida e executa a transição de estado (`State`) da solicitação. | 

## 🚀 Como Executar a Aplicação

### Pré-requisitos

* **Docker** e **Docker Compose** instalados

* Portas `3000`, `8080` e `5433` disponíveis no ambiente

### Passo a passo com Docker Compose

1. **Clone o repositório e acesse o diretório raiz:**

   ```
   git clone https://github.com/deborajaldir/conecta-rede.git
   cd conecta-rede
   
   ```

2. **Configure as variáveis de ambiente:**
   Nenhuma credencial fica exposta no código-fonte. Copie o arquivo de exemplo para criar o arquivo local `.env` (ignorado pelo Git) e defina o usuário e a senha do banco, usados tanto pelo PostgreSQL quanto pela API. Se o `.env` não for criado, o Compose usa os valores padrão de desenvolvimento (`postgres` / `postgres`).

   ```
   cp .env.example .env
   
   ```

3. **Inicie todos os serviços (Front-end, API e Banco de Dados):**

   ```
   docker compose up --build
   
   ```

4. **Acesse os ambientes:**

   * **Aplicação Web (React):** `http://localhost:3000`

   * **API REST (Spring Boot):** `http://localhost:8080/api/solicitacoes`

   * **PostgreSQL:** `localhost:5433` (banco `conectarede`)

## 🧪 Testes Automatizados e Qualidade

A suíte de testes unitários foi construída com **JUnit 5** e **Mockito** (que isola o repositório no teste do service) para validar as regras de enquadramento de todos os tipos de acesso (residencial, comercial, industrial e geração distribuída), incluindo os valores-limite de potência, e assegurar que todas as transições válidas e inválidas da máquina de estados se comportem conforme especificado, prevenindo regressões durante evoluções do código.

Para executar os testes localmente (requer Java 17):

```
cd backend
./mvnw test

```

## 📋 Escopo Atual e Roadmap de Evolução

### Decisões de Escopo

* **Regras Técnicas Simuladas:** Os critérios de enquadramento por `kW` e o fluxo de aprovação representam uma simulação estruturada do domínio elétrico, sem vínculo com módulos tarifários ou normativas regulatórias específicas da ANEEL.

* **Evolução de Esquema:** O Hibernate (`ddl-auto: update`) gerencia a criação automática das tabelas no ambiente containerizado. Em cenários de produção crítica, o roadmap prevê a adoção de migrações versionadas com **Flyway** ou **Liquibase**.

* **Modelo de Entrada:** Por simplicidade, a entidade `Solicitacao` é usada diretamente como corpo da requisição. Em evolução futura, o roadmap prevê DTOs de entrada e saída, além de `@Transactional` e controle de concorrência otimista (`@Version`).

### Próximos Passos (Evolução Arquitetural)

* **Segurança e Controle de Acesso:** Implementação de autenticação e autorização baseadas em **OAuth2 / OpenID Connect (JWT)** com perfis distintos para solicitantes e analistas técnicos.

* **Processamento Assíncrono e Eventos:** Integração com broker de mensageria (**ActiveMQ** ou RabbitMQ) para notificação assíncrona de mudanças de status e integração com sistemas legados de engenharia/medição.

* **Dados Geoespaciais:** Extensão do PostgreSQL com **PostGIS** para georreferenciamento das unidades consumidoras e análise de proximidade com subestações e alimentadores.

* **Observabilidade:** Instrumentação com **OpenTelemetry** para rastreamento distribuído e métricas de desempenho da API.

## 🤖 Uso de Inteligência Artificial no Desenvolvimento

Ferramentas de inteligência artificial generativa foram empregadas como apoio de engenharia durante o ciclo de desenvolvimento para:

* Estruturação inicial do ambiente multi-container com Docker Compose e Nginx.

* Revisão de cenários de borda na implementação dos padrões **Strategy** e **State** e geração de casos de teste unitários com Mockito.

* Apoio na depuração de integração entre API REST, JPA/Hibernate e interface React.

Toda a modelagem de domínio, regras de transição, arquitetura em camadas, tratamento de exceções e validações funcionais foram projetados, revisados e testados manualmente.