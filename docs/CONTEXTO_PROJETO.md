# Contexto do projeto

O TP2-2026-2-Backend é a API de um sistema de gestão de veículos. Ela mantém o catálogo de carros, identifica sua posição no pátio por setor e vaga, cadastra clientes com seus endereços e registra compras de veículos com Pix estático e confirmação administrativa manual. O comprador é associado à compra pelo `subject` do Keycloak; não há vínculo automático com o cadastro administrativo de `Cliente`. O módulo Maven fica em `topicos2-backend/`.

## Stack e organização

| Componente | Escolha no projeto |
| --- | --- |
| Build | Java 25, Maven Wrapper e plataforma Quarkus 3.39.3, definidos no [pom.xml](../topicos2-backend/pom.xml). |
| API | Quarkus REST com Jakarta REST, Jackson para JSON e SmallRye OpenAPI para a descrição HTTP. |
| Identidade e acesso | O Angular envia credenciais à API Quarkus, que autentica no Keycloak por OIDC Direct Access Grant. O backend mantém access/refresh tokens em cookies HttpOnly e valida o access token via Quarkus OIDC; Angular não recebe tokens nem chama o Keycloak. |
| Aplicação | CDI (Quarkus Arc) injeta serviços e repositórios. Hibernate Validator valida os DTOs anotados. |
| Persistência | PostgreSQL via JDBC, Hibernate ORM/JPA e repositórios Panache. Compras registram preço congelado, reserva, TXID Pix e auditoria da revisão manual; imagens ficam em armazenamento de objetos compatível com S3. Escritas no banco ficam em serviços transacionais. |
| Pagamentos | O backend monta um BR Code Pix estático com a chave do recebedor configurada localmente. O Angular gera a imagem QR a partir do código copia e cola. Um administrador confere o crédito no extrato Nubank e confirma a compra; não há API, webhook ou confirmação automática. |
| Testes e distribuição | Quarkus JUnit e REST Assured exercitam a API. O módulo inclui Dockerfiles para JVM e executáveis nativos; o repositório também contém uma stack local Docker Compose com Nginx, Quarkus, PostgreSQL/Flyway, Keycloak e SeaweedFS. |

Em [br/unitins](../topicos2-backend/src/main/java/br/unitins), `resource/` define rotas e converte resultados em DTOs, `dto/` define os contratos de entrada e saída, `service/` implementa os casos de uso, `repository/` concentra o acesso ao banco e `model/` contém entidades e enums. Todos os registros persistentes herdam a chave numérica de `DefaultEntity`; carros também têm um código de negócio único, imutável e gerado por sequência independente. A imagem fica em tabela própria e é servida por uma rota binária; a cobrança Pix é criada e consultada pelo serviço do backend, sem expor o access token ao navegador.

## Estado atual

| Área | Implementado |
| --- | --- |
| Catálogo | Cadastro, edição, consulta e exclusão de carros, marcas, categorias e cores. Cada carro recebe um código legível único (`CAR-000001`), gerado por sequência própria, além do ID interno. Há filtros, paginação, consulta de status de uso e envio, leitura, download e remoção de imagens de carro em armazenamento S3. A rota inicial do frontend apresenta uma landing page cinematográfica com capítulos de rolagem e um carro com foto por categoria distinta; cada categoria tem texto próprio, enquanto preço e status de uso ficam no catálogo `/carros`. |
| Compra e pagamento | Carros têm preço e situação comercial. Clientes autenticados reservam um veículo e recebem QR Pix estático e código copia e cola, com valor e TXID específicos da compra; a área do cliente lista suas reservas em qualquer status. `ADMIN` consulta reservas aguardando pagamento e confirmadas e pode confirmar ou cancelar apenas as pendentes, após conferência do extrato; confirmar marca o carro como vendido, cancelar libera a reserva. Como o QR estático não expira nem pode ser revogado, cancelamentos e eventuais pagamentos tardios exigem tratamento manual. |
| Pátio | Cadastro de setores com dimensões de grade e de vagas com coordenadas. A API permite associar e liberar carros e verifica conflitos de ocupação. |
| Clientes e território | Cadastro de clientes com validação de CPF e endereços aninhados. Estados, municípios e endereços também têm rotas próprias. |
| Autenticação e autorização | Cadastro e login pela interface do projeto, consulta/renovação da sessão e logout via backend no Keycloak; papéis `ADMIN` e `CLIENTE`. A landing page e o catálogo refletem a sessão ativa, exibem o nome da conta e permitem sair. A administração da API exige `ADMIN`; leituras públicas do catálogo permanecem disponíveis. Senhas e tokens não são persistidos no banco; compras mantêm apenas o `sub` e o e-mail do comprador como referência. |
| Dados de exemplo | [import.sql](../topicos2-backend/src/main/resources/import.sql) popula dev/test; Flyway aplica os mesmos domínios na VPS a partir de `db/migration/V1__initial_schema.sql`. Os carros têm preço simbólico de R$ 1,00 e situação `DISPONIVEL`. Na inicialização, o serviço de imagens associa os PNGs aos modelos correspondentes. |
| VPS local | `docker-compose.yml` isola os serviços de aplicação na rede `private` e conecta somente o Nginx também à rede de entrada `edge`, publicando a porta 80. Backend em perfil `prod`, migração Flyway, bootstrap idempotente do `ADMIN` e healthchecks foram validados em PostgreSQL limpo. SPA/API, login e rota autenticada passaram; backup e `docker compose restart` confirmaram persistência dos sete carros de exemplo. |
| Testes existentes | [Suíte HTTP](../topicos2-backend/src/test/java/br/unitins) com testes de catálogo, compras, clientes, endereços, divisão territorial e pátio. |

## Ambiente local e pendências identificadas no código

A [configuração](../topicos2-backend/src/main/resources/application.properties) aponta para PostgreSQL em `localhost:5432/topicos2db`, desativa Dev Services e permite CORS para `http://localhost:4200` por padrão, configurável pela variável `CORS_ORIGINS`. Para executar no Windows, entre em `topicos2-backend/` e use `.\mvnw.cmd quarkus:dev` com JDK 25 e uma base de desenvolvimento descartável. O perfil de desenvolvimento mantém `drop-and-create` e `import.sql`; no perfil `prod`, Flyway aplica `db/migration/` e o Hibernate valida o esquema. O armazenamento de objetos local executa SeaweedFS diretamente no Windows, pelo script `topicos2-backend/start-storage.ps1`, sem Docker; seus dados ficam em `%LOCALAPPDATA%\SeaweedFS`.

O catálogo e a administração podem ser usados sem dados Pix. Para habilitar o checkout, configure localmente `PIX_RECEIVER_KEY`, `PIX_MERCHANT_NAME` e `PIX_MERCHANT_CITY` no processo do backend. A chave deve pertencer à conta Nubank PJ recebedora. Sem esses dados, apenas o checkout retorna erro explícito; em produção, as três variáveis são obrigatórias. O valor enviado pelo cliente movimenta dinheiro real diretamente para a conta associada à chave Pix. O backend não confirma transferências automaticamente. Consulte o guia de execução antes de testar.

- **Testes Quarkus.** A suíte continua sem configuração de banco exclusiva e usa `drop-and-create`; não a execute contra uma base com dados que precisem ser preservados.
- **Validação do catálogo.** Os DTOs de carro, marca, cor e categoria não declaram restrições de entrada. O tratamento de IDs inválidos e registros ausentes também varia entre serviços. O serviço de carros valida o status e os vínculos no cadastro e na edição e sinaliza carro ausente na consulta e na edição. A atualização de cor ainda pode terminar silenciosamente quando o ID não existe.
- **Teste herdado.** `GreetingResourceTest` espera uma resposta em `/hello`, mas não há recurso correspondente entre as rotas atuais. Revisar a expectativa desse teste e de sua variante de integração.
- **Concorrência no pátio.** A unicidade da posição de uma vaga é verificada por consulta no serviço. O mapeamento JPA não declara restrição composta para setor, linha e coluna, permitindo que gravações simultâneas contornem a verificação.
- **Provisionamento do Keycloak.** No modo sem Docker, o realm/client são importados pelos scripts `topicos2-backend/start-keycloak.ps1` e `topicos2-backend/configure-keycloak.ps1`; os segredos locais ficam fora do repositório. No Compose, `.env` alimenta um bootstrap idempotente que importa o realm, associa o escopo `kc-admin-api`, configura a conta de serviço e cria o `ADMIN` inicial. Consulte o [guia de execução](COMO_EXECUTAR_PROJETO.md).

- **Inicialização local.** Para desenvolvimento, iniciar o SeaweedFS antes do Quarkus; a API conecta ao endpoint S3 em `localhost:8333` e cria o bucket `car-images` se necessário. O script valida o SHA-256 do executável oficial antes de iniciá-lo.

Os fluxos estão detalhados nas [regras de negócio](REGRAS_NEGOCIO.md). O [modelo de dados](modelo.plantuml) acompanha as entidades JPA; o diagrama legado em `src/main/diagrams/` também representa a referência da imagem no armazenamento S3. O procedimento operacional da nova stack está em [DEPLOY_VPS_LOCAL.md](DEPLOY_VPS_LOCAL.md).
