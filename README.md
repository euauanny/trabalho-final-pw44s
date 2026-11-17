# PinkChic — Administração do e-commerce (PW45S)

Continuação do [projeto de Programação para Web](https://github.com/euauanny/trabalho-final-pw44s), de Auanny Comerlato. Esta etapa implementa somente RF01–RF11 e RNF01–RNF05 do trabalho de PW45S.

## Base utilizada

O [repositório do professor Vinícius Pegorini](https://github.com/viniciuspegorini/pw45s), consultado no commit `f36f622`, orientou a organização por camadas e os exemplos de:

- `aula01`: OpenAPI e migrações Flyway;
- `aula03` e `aula04`: permissões e controle de acesso no servidor e no cliente;
- `aula07`: upload e separação do serviço de armazenamento;
- `aula11`/`aula13`: filtros com Spring Data JPA Specifications;
- `aula10`: serviços de apoio com Docker.

A implementação foi adaptada ao domínio de pedidos da PinkChic. Os pacotes `pw44s` foram preservados para manter a continuidade da parte 1. Não foram incluídos Google login, IA, recuperação de senha ou outros opcionais das aulas.

## Tecnologias

- Front-end: React 19, TypeScript 6, Vite 8, React Router, PrimeReact e Axios.
- Back-end: Java 21+, Spring Boot 4.0.3, Spring Security/JWT, JPA, Bean Validation, Lombok e MapStruct.
- PostgreSQL 17, Flyway, OpenAPI 3/Swagger UI e Spring Mail.
- Anexos em disco, com detecção do conteúdo por Apache Tika.
- Mailpit para receber e visualizar e-mails durante o desenvolvimento.

## Como executar

Pré-requisitos: JDK 21 ou superior, Node.js **22.12+** (ou 20.19+), Docker Desktop em execução. Maven Wrapper está incluído no servidor.

### 1. Banco e e-mail

Na raiz do projeto:

```powershell
docker compose up -d
```

O Compose inicia PostgreSQL em `localhost:5432` e Mailpit em `localhost:1025`. A interface do Mailpit fica em [http://localhost:8025](http://localhost:8025).

Se essas portas estiverem ocupadas, ajuste os mapeamentos do Compose e as variáveis de conexão correspondentes. O banco usa um volume persistente. `docker compose down` interrompe os serviços e conserva os dados; não remova o volume se quiser conservar as alterações.

### 2. Servidor

Em outro terminal PowerShell:

```powershell
cd server
.\mvnw.cmd spring-boot:run
```

Também é possível usar `mvn spring-boot:run` com Maven instalado. No Linux/macOS: `./mvnw spring-boot:run`.

O Flyway cria e versiona as tabelas e insere os exemplos no primeiro início. Hibernate apenas valida o esquema; não apaga nem recria os dados a cada inicialização.

- API: [http://localhost:8080](http://localhost:8080).
- Swagger UI: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html).
- OpenAPI JSON: [http://localhost:8080/v3/api-docs](http://localhost:8080/v3/api-docs).

### 3. Cliente

Em outro terminal, a partir da raiz:

```powershell
cd client
npm.cmd ci
npm.cmd run dev
```

Abra [http://localhost:5173](http://localhost:5173). Após o login, a aplicação abre o painel administrativo.

### Contas de demonstração

| Usuário | Senha | Perfil |
|---|---|---|
| `admin` | `Senha123@` | ADMIN |
| `operador` | `Senha123@` | OPERADOR |
| `visualizador` | `Senha123@` | VISUALIZADOR |

Essas credenciais são apenas para desenvolvimento/apresentação. O cliente fictício dos pedidos é `cliente@example.com`; ele está na mesma tabela de usuários, mas permanece inativo e sem perfil administrativo.

## Fluxo de uso

1. Em **Criar conta**, um novo usuário se cadastra e fica inativo e sem perfil.
2. Um ADMIN entra em **Usuários**, escolhe ADMIN, OPERADOR ou VISUALIZADOR, marca **Ativo** e salva.
3. O usuário ativado pode entrar. Contas inativas não autenticam. A desativação também invalida o acesso com tokens já emitidos.
4. O painel exibe as quantidades por situação e vendas dos últimos 12 meses, incluindo o mês atual. Pedidos cancelados e aguardando pagamento não contam como vendas; os valores são agrupados pela data de criação do pedido. Meses sem vendas aparecem com zero.
5. Em **Pedidos**, é possível filtrar por situação, nome/e-mail do cliente e datas inicial/final inclusivas. Paginação e ordenação são feitas pela API; campos permitidos: data, número, valor e situação.
6. Nos detalhes aparecem cliente, endereço, itens, valores, anexos e histórico.
7. ADMIN e OPERADOR podem alterar situações e anexar arquivos. VISUALIZADOR tem apenas leitura, incluindo visualizar e baixar anexos.
8. Cada alteração válida grava histórico e uma mensagem na fila de e-mails na mesma transação. O envio ocorre após o commit; consulte o Mailpit para ver a mensagem.

### Ciclo de vida

O texto recebido não incluía a imagem do diagrama. Foi adotada a seguinte regra explícita:

```text
AGUARDANDO_PAGAMENTO → PAGO → EM_SEPARACAO → EM_TRANSPORTE → ENTREGUE
         ↓              ↓          ↓
     CANCELADO      CANCELADO  CANCELADO
```

- Não é permitido pular etapas nem repetir a situação atual.
- ENTREGUE e CANCELADO são finais.
- EM_TRANSPORTE exige um anexo do tipo NOTA_FISCAL, em PDF, associado ao mesmo pedido.
- Transições inválidas retornam HTTP 409, sem alterar o pedido, criar histórico ou agendar e-mail.
- Alterações concorrentes do mesmo pedido são serializadas com bloqueio no banco.

### Anexos

- Tipos: nota fiscal, comprovante de pagamento e outros documentos.
- Formatos aceitos: PDF, PNG e JPEG; nota fiscal aceita somente PDF.
- Limite: 10 MB por arquivo. O tipo MIME informado é comparado à assinatura detectada no conteúdo.
- A detecção verifica o formato, não a validade fiscal ou jurídica do documento.
- Os arquivos recebem nomes internos aleatórios e ficam em `server/uploads/`, fora do Git. Os metadados ficam no banco.
- A visualização e o download exigem autenticação e vínculo entre o anexo e o pedido informado.
- Faça backup do banco e da pasta de uploads juntos. Em produção, configure um diretório persistente.

### E-mails e logs

A fila persistente `tb_email_notification` evita perder a notificação se o SMTP estiver fora do ar. O servidor consulta a fila a cada 10 segundos e repete falhas com espera progressiva de até 30 minutos. Os logs técnicos registram atualização do pedido, upload, envio e falha de e-mail, com os identificadores envolvidos. O histórico de status fica em `tb_order_history`.

O envio usa o modelo de entrega "pelo menos uma vez": uma interrupção entre o aceite do SMTP e a confirmação no banco pode gerar repetição. Em desenvolvimento, o Mailpit captura as mensagens sem enviá-las a destinatários externos. Envio com documento anexado e aviso de ativação de conta não fazem parte desta entrega obrigatória.

Logs: console e `server/logs/pinkchic.log`.

## Configuração por ambiente

| Variável | Padrão de desenvolvimento |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/pinkchic` |
| `DB_USER`, `DB_PASSWORD` | `pinkchic` |
| `MAIL_HOST`, `MAIL_PORT` | `localhost`, `1025` |
| `MAIL_FROM` | `pedidos@pinkchic.local` |
| `MAIL_USER`, `MAIL_PASSWORD` | vazios |
| `MAIL_AUTH`, `MAIL_TLS` | `false` |
| `JWT_SECRET` | chave local de desenvolvimento; substitua para publicar |
| `UPLOAD_DIRECTORY` | `./uploads`, relativo ao diretório do servidor |
| `SERVER_PORT` | `8080` |
| `VITE_API_URL` | `http://localhost:8080` |

Defina as variáveis no terminal antes de iniciar o processo correspondente. Exemplo: `$env:SERVER_PORT='8081'`. Para o front-end, também é possível criar `client/.env.local` com `VITE_API_URL=http://localhost:8081`.

## Endpoints principais

| Método e rota | Acesso | Objetivo |
|---|---|---|
| `POST /users` | público | autocadastro inativo |
| `POST /login` | público | autenticação JWT |
| `GET /auth/session` | autenticado | sessão e permissões atuais |
| `GET /admin/dashboard` | três perfis | indicadores |
| `GET /admin/orders` | três perfis | filtros, paginação e ordenação |
| `GET /admin/orders/{id}` | três perfis | detalhes e histórico |
| `PATCH /admin/orders/{id}/status` | ADMIN / OPERADOR | alterar situação |
| `POST /admin/orders/{id}/attachments` | ADMIN / OPERADOR | multipart: `file` e `type` |
| `GET /admin/orders/{orderId}/attachments/{id}` | três perfis | visualizar; `?download=true` para baixar |
| `GET /admin/users` | ADMIN | usuários paginados |
| `PATCH /admin/users/{id}/access` | ADMIN | `{active, role}` |

No Swagger, autentique com `POST /login` e cole apenas o token em **Authorize → bearerAuth**. O logout remove o token do navegador. Um administrador não pode desativar a própria conta nem retirar seu próprio perfil ADMIN.

## Organização

```text
client/src/admin/          telas, serviços e componentes administrativos
client/src/context/        autenticação e contextos da parte 1
server/src/main/java/.../admin/
  controller/              endpoints administrativos
  dto/                     contratos de entrada e saída
  model/                   histórico, anexos e fila de e-mails
  repository/              acesso aos dados
  service/                 regras, armazenamento e envio de e-mails
server/src/main/resources/db/migration/
  V1__schema.sql           estrutura e índices
  V2__example_data.sql     perfis, clientes, catálogo e pedidos de exemplo
docker-compose.yml         PostgreSQL e Mailpit
```

As telas da loja da parte 1 continuam no código; o catálogo pode ser acessado em `/store`. O foco desta etapa e dos novos fluxos é a administração. Alterações genéricas de pedidos da API anterior foram bloqueadas para impedir que contornem o ciclo de vida administrativo.

## Verificações

```powershell
# Cliente
cd client
npm.cmd run build
npm.cmd run lint

# Servidor, em outro terminal
cd server
.\mvnw.cmd test
```

As verificações automatizadas do servidor usam H2 em modo PostgreSQL com as mesmas migrações Flyway e não dependem de Docker. Cobrem os fluxos obrigatórios, incluindo bloqueio de acesso, transições, nota fiscal, arquivos inválidos, filtros, histórico e fila de notificações. Não substituem a conferência do SMTP e do PostgreSQL em execução.

Os testes Cypress originais em `client/cypress/crud.cy.js` pertencem à parte 1: pressupõem ativação imediata do cadastro e entrada no catálogo, portanto não representam o novo fluxo administrativo.

## Cobertura dos requisitos obrigatórios

| Requisito | Implementação |
|---|---|
| RF01–RF03 | autocadastro inativo, JWT, controle por perfil, gestão de usuários |
| RF04 | totais por status e gráfico mensal dos últimos 12 meses |
| RF05–RF07 | lista paginada/filtrada, detalhes e transições validadas |
| RF08 | anexos classificados, upload, visualização e download |
| RF09–RF11 | e-mail por mudança, histórico e logs técnicos |
| RNF01 | OpenAPI 3 e Swagger UI |
| RNF02 | migrações Flyway |
| RNF03 | Bean Validation e tratamento global de erros |
| RNF04 | MIME, conteúdo e tamanho dos anexos |
| RNF05 | paginação e ordenação no servidor |

Não foram implementados os requisitos opcionais RF12–RF18 e RNF06–RNF09 como funcionalidades adicionais da aplicação. As verificações automatizadas existentes servem para validar esta implementação.
