# VPS local com Docker Compose

Este ambiente simula uma implantação de produção localmente. No Windows, use
Docker Desktop com o mecanismo WSL2 habilitado. Os scripts Bash podem ser
executados pelo Git Bash ou por uma distribuição Linux no WSL2, desde que
Docker Compose, OpenSSL e Node.js estejam disponíveis no `PATH`. Os repositórios
Backend e Frontend devem estar lado a lado, ou `FRONTEND_CONTEXT` em `.env` deve
apontar para `frontend-tp2`.

## Preparar e subir

Na raiz do repositório Backend:

```sh
bash deploy/scripts/setup-vps.sh
```

O script valida Docker, Docker Compose, OpenSSL e Node.js, cria `.env` sem
sobrescrever uma configuração existente e gera senhas aleatórias. Também prepara
a importação do realm, as credenciais S3 e as definições autenticadas do
RabbitMQ. `.env`, `.local/`, backups e arquivos de chave estão ignorados pelo
Git. Revise `.env`; para habilitar o checkout, configure
`MERCADOPAGO_ACCESS_TOKEN`, `MERCADOPAGO_WEBHOOK_SECRET` e
`MERCADOPAGO_WEBHOOK_URL` com credenciais da aplicação do Mercado Pago. Em
produção a URL precisa ser pública e HTTPS, por exemplo
`https://seu-dominio/api/compras/webhook/mercado-pago`. Não versione nem
compartilhe o `.env`; use credenciais de teste durante a validação.

```sh
docker compose config
docker compose up -d --build
docker compose ps --all
```

O Nginx é o único serviço com porta publicada: `HTTP_PORT` (80 por padrão).
Ele conecta a rede de entrada `edge` à rede interna `private`; PostgreSQL,
Keycloak, SeaweedFS e RabbitMQ permanecem apenas na rede interna `private`, e o
backend conecta `private` e `egress` para chamadas de saída HTTPS ao Mercado Pago
sem publicar portas no host. A SPA responde em `http://localhost`; a API é
disponibilizada sob `/api`. O healthcheck do backend (inclui conexão com o banco)
fica em `http://localhost/api/q/health/ready`; `/api/carros` é uma rota pública.

Na primeira inicialização, o PostgreSQL cria `topicos2db` e `keycloak`; Flyway
cria o esquema e os dados de exemplo do e-commerce. O serviço de bootstrap
importa e configura o realm, associa o escopo `kc-admin-api`, configura a conta
de serviço e cria o usuário com papel `ADMIN`. O bootstrap é idempotente: se a
conta já existir, preserva a senha.

O login da aplicação é `INITIAL_ADMIN_EMAIL` (padrão
`admin@local.test`) e a senha gerada está em `INITIAL_ADMIN_PASSWORD` no `.env`.
Depois do primeiro acesso, troque-a com:

```sh
bash deploy/scripts/change-admin-password.sh
```

As credenciais do administrador técnico do Keycloak estão em
`KEYCLOAK_ADMIN_USERNAME` e `KEYCLOAK_ADMIN_PASSWORD` no mesmo arquivo. Não
compartilhe nem versione o `.env`.

## Validação executada

A stack foi construída e iniciada com Docker Desktop/WSL2. PostgreSQL, Keycloak,
bootstrap do administrador, SeaweedFS, backend e Nginx ficaram saudáveis. A
migration Flyway V1 foi aplicada em banco vazio; a SPA, o reload de `/carros`, o
healthcheck da API, a rota pública `/api/carros`, o login do ADMIN e uma rota
protegida foram testados via `http://localhost`. O backup `.sql.gz` foi gerado e
validado, e `docker compose restart` preservou a migration e os sete carros de
exemplo. Somente o Nginx publica a porta 80 no host.

## Operação

```sh
docker compose logs -f
docker compose logs backend postgres
docker compose restart
docker compose down
docker compose up -d --build
```

`docker compose down` mantém os volumes nomeados `postgres_data` e
`seaweed_data`. Evite `docker compose down -v` quando quiser preservar banco e
imagens. Para atualizar, faça um backup e execute `docker compose up -d --build`.

## Backup e restauração

O script gera um `.sql.gz` com os bancos do e-commerce e do Keycloak:

```sh
bash deploy/scripts/backup-db.sh
```

Os backups são gravados em `backups/` com permissões restritas e não são
versionados. O backup SQL não inclui imagens: elas persistem no volume
`seaweed_data` e precisam de uma cópia/snapshot separado para recuperação
completa.

Para restaurar em uma stack já inicializada, pare os serviços consumidores,
recrie os bancos vazios e importe o arquivo (os comandos usam os nomes e
usuários padrão do `.env`; ajuste se necessário):

```sh
docker compose stop nginx backend keycloak-bootstrap keycloak
docker compose exec -T postgres psql -U postgres -d postgres \
  -c 'DROP DATABASE IF EXISTS topicos2db WITH (FORCE);'
docker compose exec -T postgres psql -U postgres -d postgres \
  -c 'DROP DATABASE IF EXISTS keycloak WITH (FORCE);'
docker compose exec -T postgres createdb -U postgres -O topicos2 topicos2db
docker compose exec -T postgres createdb -U postgres -O keycloak keycloak
gzip -dc backups/ARQUIVO.sql.gz \
  | docker compose exec -T postgres psql -U postgres -d postgres
docker compose up -d
```

Faça um backup antes de restaurar: esse procedimento substitui os bancos
existentes. Para recuperação integral, restaure também o volume/imagem de
`seaweed_data`.

## Checklist para uma VPS Linux com HTTPS

- Configure domínio e HTTPS válido no proxy reverso.
- Defina `PUBLIC_BASE_URL=https://seu-dominio` e
  `AUTH_COOKIE_SECURE=true` em `.env`.
- Use valores exclusivos para todos os segredos; não reutilize o `.env` local.
- Publique somente SSH, HTTP e HTTPS no firewall; mantenha banco, Keycloak,
  SeaweedFS e backend inacessíveis diretamente pela Internet.
- Configure backups SQL e do armazenamento de imagens fora da máquina e teste a
  restauração.
- Verifique healthchecks, logs, espaço em disco e renovação do certificado.
- Pix é uma transferência real: configure apenas dados de recebedor autorizados.

O backend valida JWTs assinados pelo Keycloak; não possui chave de assinatura
própria. O Keycloak gera e mantém suas chaves no banco persistente, enquanto a
credencial S3 é montada como Docker Secret somente leitura.
