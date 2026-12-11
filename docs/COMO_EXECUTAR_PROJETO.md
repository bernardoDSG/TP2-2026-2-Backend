# Como executar o projeto

Este tutorial explica como executar o projeto com Docker Compose ou, no Windows
e macOS, sem Docker. O catálogo e a administração funcionam sem conta de
pagamento. O checkout cria Pix dinâmico pelo Mercado Pago e confirma pagamentos
por webhook assinado, consultando a API do provedor. A reserva dura dois minutos;
na expiração, o backend cancela a cobrança antes de liberar o veículo. Se o
Mercado Pago já tiver aprovado o pagamento, a venda é concluída.

## VPS local com Docker Compose

Este modo sobe a aplicação em containers isolados e preserva o modo de
desenvolvimento descrito abaixo. No Windows, instale o Docker Desktop com o
backend WSL2 habilitado e execute os comandos em uma distribuição WSL2, na raiz
do repositório. O Docker Engine precisa estar iniciado. Para o procedimento
detalhado de backup, restauração e migração para uma VPS Linux, consulte
[DEPLOY_VPS_LOCAL.md](DEPLOY_VPS_LOCAL.md).

Inicialize a configuração local:

```sh
bash deploy/scripts/setup-vps.sh
```

O script requer Docker Compose, OpenSSL e Node.js, cria `.env` apenas se ainda
não existir, gera senhas fortes e prepara o arquivo de importação do Keycloak,
a configuração S3 e as definições autenticadas do RabbitMQ. Os valores ficam em
`.env` e `.local/`, ambos ignorados pelo Git. Para habilitar o checkout, configure
`MERCADOPAGO_ACCESS_TOKEN`, `MERCADOPAGO_WEBHOOK_SECRET` e
`MERCADOPAGO_WEBHOOK_URL` em `.env`. A URL deve ser pública e HTTPS em produção,
por exemplo `https://seu-dominio/api/compras/webhook/mercado-pago`. O valor da
taxa continua configurável por `PIX_RESERVATION_AMOUNT` (padrão `500.00`).
Use credenciais de teste durante a validação e não compartilhe nem versione
tokens/segredos. O Pix de produção movimenta dinheiro real.
Se já existia um `.env`, execute o script novamente para adicionar a senha
gerada do RabbitMQ sem substituir os valores locais existentes.
O valor padrão de `FRONTEND_CONTEXT` assume que as pastas dos repositórios
Backend e Frontend ficam lado a lado; ajuste-o se estiverem em locais diferentes.

Valide e suba a stack:

```sh
docker compose config
docker compose up -d --build
docker compose ps --all
```

O único serviço publicado externamente é o Nginx, na porta definida por
`HTTP_PORT` (80 por padrão). PostgreSQL, Keycloak, SeaweedFS e backend permanecem
na rede privada do Compose; RabbitMQ fica disponível apenas em `127.0.0.1`
nas portas 5672 e 15672 para desenvolvimento e administração local. O Nginx serve a SPA, redireciona `/api/*` ao backend e
permite uploads de até 6 MiB na borda; a aplicação mantém o limite de arquivo
de 5 MiB. O banco e as imagens ficam nos volumes nomeados `postgres_data` e
`seaweed_data` e `rabbitmq_data`.

No primeiro início, o PostgreSQL cria os bancos da aplicação e do Keycloak;
Flyway aplica as migrations versionadas atuais no banco da aplicação, inclusive
as alterações de compra e pagamento Mercado Pago e os dados de exemplo. O serviço de bootstrap cria, de forma idempotente, o usuário
`ADMIN` no realm `ecommerce` e prepara a conta de serviço do backend. A senha
inicial do administrador da aplicação fica na variável
`INITIAL_ADMIN_PASSWORD` de `.env`; o e-mail padrão é `admin@local.test`. Troque
a senha logo após entrar:

```sh
bash deploy/scripts/change-admin-password.sh
```

As credenciais do administrador operacional do próprio Keycloak também ficam
em `.env`. Se o usuário da aplicação já existir no volume persistente, o
bootstrap preserva a senha existente.

Abra `http://localhost` para ver a landing page inicial, com fotos dos veículos
e transições acionadas pela rolagem. A apresentação destaca até três categorias
distintas, cada uma com seu texto; preços e status de uso ficam no catálogo.
Use **Explorar catálogo** para abrir `/carros`; a apresentação também contém
links para os detalhes dos carros.
Para conferir a SPA e recarregar uma rota interna, acesse uma página do catálogo
e atualize o navegador. O healthcheck do backend está em
`http://localhost/api/q/health/ready`, e o endpoint público do catálogo em
`http://localhost/api/carros`. A chave de assinatura dos tokens é gerada e
gerenciada pelo próprio Keycloak e persistida no banco dele; a aplicação não
mantém uma chave JWT própria.

Comandos operacionais:

```sh
docker compose logs -f
docker compose logs backend postgres
docker compose restart
docker compose down
docker compose up -d --build
bash deploy/scripts/backup-db.sh
```

`docker compose down` preserva os volumes; não use `docker compose down -v` se
quiser manter os dados. O backup cria `backups/*.sql.gz` com os bancos da
aplicação e do Keycloak; a pasta é ignorada pelo Git. Para restaurar em uma
instalação já iniciada, primeiro pare os consumidores e recrie os dois bancos
(isso substitui seus dados atuais). Os comandos abaixo usam os nomes e usuários
padrão gerados no `.env`; ajuste-os se você os alterou:

```sh
docker compose stop nginx backend keycloak-bootstrap keycloak
docker compose exec -T postgres psql -U postgres -d postgres \
  -c 'DROP DATABASE IF EXISTS topicos2db WITH (FORCE);'
docker compose exec -T postgres psql -U postgres -d postgres \
  -c 'DROP DATABASE IF EXISTS keycloak WITH (FORCE);'
docker compose exec -T postgres createdb -U postgres -O topicos2 topicos2db
docker compose exec -T postgres createdb -U postgres -O keycloak keycloak
gzip -dc backups/ARQUIVO.sql.gz | docker compose exec -T postgres psql -U postgres -d postgres
docker compose up -d
```

Para atualizar a stack sem perder dados, faça um backup e use
`docker compose up -d --build`; não remova os volumes. Em uma VPS Linux na
nuvem, configure um domínio, HTTPS no proxy, `PUBLIC_BASE_URL` com a origem
HTTPS e `AUTH_COOKIE_SECURE=true`; use senhas/credenciais exclusivas, firewall
permitindo somente SSH/HTTP/HTTPS, backups externos testados e monitoramento.
Não exponha diretamente as portas internas nem reutilize `.env` local.

## 1. Pré-requisitos

Instale e deixe disponíveis no `PATH`:

- JDK 25;
- PostgreSQL iniciado;
- Keycloak 26.8.2 ou superior;
- Node.js e npm;
- conexão com a internet na primeira execução, para baixar as dependências e o
  SeaweedFS.

Extraia o ZIP mantendo as pastas do backend e do frontend. Os comandos abaixo
devem ser executados dentro das respectivas pastas: `topicos2-backend` (a que
contém `mvnw.cmd` no Windows e `mvnw` no macOS) e `frontend-tp2` (a que contém
`package.json`).

### Se o Windows bloquear scripts PowerShell

Os scripts do Keycloak e o script do SeaweedFS são arquivos `.ps1`. Primeiro
verifique qual política está ativa:

```powershell
Get-ExecutionPolicy -List
```

Se `MachinePolicy` ou `UserPolicy` estiver definido, a execução é controlada por
uma política da organização. Não tente contorná-la: solicite à equipe de TI uma
forma aprovada de executar os scripts (por exemplo, uma versão assinada ou
autorizada). `-ExecutionPolicy Bypass` não substitui nem sobrepõe essas políticas
e também não contorna bloqueios do AppLocker ou do Windows Defender Application
Control (WDAC).

Se não houver política da organização aplicada e o bloqueio for apenas a
política local do PowerShell, há duas opções temporárias. Na própria janela do
PowerShell, permita os scripts somente até fechar essa janela:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```

Depois execute os comandos normais deste guia. Ou, no Prompt de Comando (`cmd`),
inicie um script em um processo PowerShell separado:

```bat
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\start-storage.ps1"
```

Para o Keycloak, use `start-keycloak.ps1` no lugar de `start-storage.ps1`;
defina também a pasta onde o Keycloak foi extraído:

```cmd
set "KEYCLOAK_HOME=C:\caminho\para\keycloak"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\start-keycloak.ps1"
```

Para a configuração inicial, execute em outro Prompt de Comando, novamente na
pasta `topicos2-backend`:

```cmd
set "KEYCLOAK_HOME=C:\caminho\para\keycloak"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File ".\configure-keycloak.ps1" -AdminEmail "admin@exemplo.com"
```

Execute o comando do SeaweedFS também na pasta `topicos2-backend`. A opção por
processo não altera a política permanentemente; ao abrir outra janela, será
necessário repeti-la. Se o computador for gerenciado e a organização bloquear a
execução, use o procedimento aprovado pela TI.

## 2. Configure o banco de dados

O backend espera PostgreSQL em `localhost:5432`, com:

- banco: `topicos2db`;
- usuário: `topicos2`;
- senha: `123456`.

Se o banco e o usuário ainda não existirem, crie-os no PostgreSQL como
administrador:

```sql
CREATE ROLE topicos2 WITH LOGIN PASSWORD '123456';
CREATE DATABASE topicos2db OWNER topicos2;
```

Se já estiverem configurados, não é necessário executar esses comandos. A
configuração fica em
[`topicos2-backend/src/main/resources/application.properties`](../topicos2-backend/src/main/resources/application.properties).

> **Atenção:** no ambiente atual, o Hibernate está configurado com
> `drop-and-create`. Ao iniciar o backend, as tabelas são recriadas e os dados
> anteriores do banco são apagados. Use uma base local descartável.

## 3. Configure e inicie o Keycloak sem console gráfico

Baixe e extraia a distribuição do Keycloak 26+. Abra um PowerShell na pasta
`topicos2-backend`, defina o caminho da distribuição e execute o script:

```powershell
$env:KEYCLOAK_HOME = "C:\caminho\para\keycloak"
.\start-keycloak.ps1
```

Se o PowerShell bloquear a execução do script, permita-a somente na janela
atual (consulte [Se o Windows bloquear scripts PowerShell](#se-o-windows-bloquear-scripts-powershell))
e tente novamente:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
```

O script solicita, sem exibir a senha, as credenciais administrativas iniciais
do Keycloak, gera um segredo aleatório para o client e importa o realm
`ecommerce` com os papéis `ADMIN` e `CLIENTE`. O segredo fica em
`%LOCALAPPDATA%\ecommerce-keycloak\client-secret`, fora do repositório. O
Keycloak permanece em execução nesse terminal na porta 8180. A importação
automática cria um realm novo; para atualizar um realm que já existe, use o
script de configuração abaixo.

Em outro PowerShell, ainda na pasta `topicos2-backend`, crie a conta inicial
`ADMIN` e configure a conta de serviço do backend sem usar a interface gráfica:

```powershell
$env:KEYCLOAK_HOME = "C:\caminho\para\keycloak"
.\configure-keycloak.ps1 -AdminEmail "admin@gmail.com"
```

O script pede a senha administrativa inicial do Keycloak e a senha da nova
conta `ADMIN` de forma segura. Ele atualiza o segredo do client, habilita o
Direct Access Grant, associa o escopo padrão `kc-admin-api` ao client do backend,
concede `manage-users` à conta de serviço e cria o usuário administrador no
realm. O escopo é necessário para a validação de audiência da Admin REST API no
Keycloak 26.8.2 ou superior. Cadastros feitos pela aplicação recebem `CLIENTE`.

O login acontece na tela do próprio projeto: Angular envia credenciais somente
ao backend, que autentica no Keycloak e mantém os tokens em cookies HttpOnly,
sem expô-los ao código Angular. O projeto usa OIDC Direct Access Grant para
permitir esse formulário próprio; esse fluxo é menos recomendado para produção
que Authorization Code com PKCE. Use HTTPS em produção e mantenha frontend e API
no mesmo site para que os cookies SameSite=Strict sejam enviados.

O realm usa `http://localhost:8180`, e a API usa `http://localhost:8080`. Para
outros endereços, configure `KEYCLOAK_URL`, `KEYCLOAK_AUTH_SERVER_URL`,
`KEYCLOAK_REALM`, `KEYCLOAK_CLIENT_ID`, `FRONTEND_URL` e `CORS_ORIGINS`.

## 4. Inicie o armazenamento de imagens

Abra um PowerShell na pasta `topicos2-backend` e execute:

```powershell
.\start-storage.ps1
```

Na primeira execução, o script baixa o SeaweedFS 4.54 do repositório oficial,
confere o SHA-256 e inicia o serviço S3 local. O executável e os arquivos
armazenados ficam em `%LOCALAPPDATA%\SeaweedFS`, fora do projeto. Não feche esse
terminal enquanto estiver usando o site. O endpoint S3 é
`http://localhost:8333`.

Se o PowerShell informar que a execução de scripts está bloqueada, permita a
execução somente nessa janela (consulte
[Se o Windows bloquear scripts PowerShell](#se-o-windows-bloquear-scripts-powershell))
e tente novamente:

```powershell
Set-ExecutionPolicy -Scope Process -ExecutionPolicy Bypass
.\start-storage.ps1
```

## 5. Inicie o backend

Abra um segundo PowerShell na pasta `topicos2-backend`. Para habilitar compras
Pix, configure as credenciais do Mercado Pago e o endereço público do webhook
somente nas variáveis de ambiente dessa janela/processo:

```powershell
$env:MERCADOPAGO_ACCESS_TOKEN = Read-Host "Access Token do Mercado Pago"
$env:MERCADOPAGO_WEBHOOK_SECRET = Read-Host "Segredo de assinatura do webhook"
$env:MERCADOPAGO_WEBHOOK_URL = Read-Host "URL pública HTTPS do webhook"
```

Configure o webhook no painel do Mercado Pago para eventos de pagamento e
aponte-o a `/api/compras/webhook/mercado-pago`. Para desenvolvimento local,
use um túnel HTTPS público autorizado. Sem as variáveis, o catálogo continua
disponível, mas o checkout retorna erro explícito. O access token e o segredo
do webhook não devem ser enviados por chat, registrados em logs ou versionados.
O endpoint administrativo de confirmação apenas consulta e sincroniza um
pagamento aprovado no Mercado Pago; não força a aprovação.

Em seguida, carregue o segredo do Keycloak e inicie a API:

```powershell
$env:KEYCLOAK_CLIENT_SECRET = [System.IO.File]::ReadAllText(
  (Join-Path $env:LOCALAPPDATA "ecommerce-keycloak\client-secret")
)
.\mvnw.cmd quarkus:dev
```

Quando iniciar, a API estará disponível em `http://localhost:8080`. Mantenha
esse terminal aberto.

## 6. Inicie o frontend

Abra um terceiro PowerShell na pasta `frontend-tp2` e instale as dependências:

```powershell
npm ci
```

Depois, inicie o Angular:

```powershell
npm start
```

Abra `http://localhost:4200` no navegador.

O catálogo de carros pode ser consultado sem login. Acesse **Entrar** para
entrar com seu e-mail e senha pela tela do projeto ou **Cadastre-se** para criar
uma conta com papel `CLIENTE`. As telas administrativas e seus endpoints exigem
um usuário com papel `ADMIN`. O Angular envia cookies HttpOnly ao backend e não
armazena senha, access token ou refresh token.

## Executar no macOS

Os comandos desta seção são executados no Terminal (zsh). Primeiro, confirme
que o JDK 25, Node.js, npm e PostgreSQL estão instalados e disponíveis. A
configuração do Keycloak usa `jq` para ler as respostas da CLI; instale-o, por
exemplo, com `brew install jq`.

```sh
java -version
node --version
npm --version
psql --version
jq --version
```

O Java deve ser a versão 25. Inicie o serviço PostgreSQL e, se o banco ainda
não existir, conecte-se como administrador (`psql postgres` em uma instalação
Homebrew, ou `psql -U postgres` se essa conta existir) e execute:

```sql
CREATE ROLE topicos2 WITH LOGIN PASSWORD '123456';
CREATE DATABASE topicos2db OWNER topicos2;
```

Mantenha os valores conforme a configuração em
`topicos2-backend/src/main/resources/application.properties`. O backend usa
`drop-and-create`, então as tabelas e os dados do banco são recriados ao iniciar.

### Inicie e configure o Keycloak

Baixe e extraia a distribuição do Keycloak 26.8.2 ou superior. Neste exemplo,
ela está em `~/Applications/keycloak-26.8.2`; ajuste o caminho se necessário.
Para baixar a versão 26.8.2 do repositório oficial:

```sh
KEYCLOAK_VERSION=26.8.2
mkdir -p "$HOME/Applications"
curl -fL "https://github.com/keycloak/keycloak/releases/download/$KEYCLOAK_VERSION/keycloak-$KEYCLOAK_VERSION.tar.gz" \
  -o "$TMPDIR/keycloak-$KEYCLOAK_VERSION.tar.gz"
tar -xzf "$TMPDIR/keycloak-$KEYCLOAK_VERSION.tar.gz" -C "$HOME/Applications"
rm "$TMPDIR/keycloak-$KEYCLOAK_VERSION.tar.gz"
```

Os comandos abaixo partem da pasta `topicos2-backend`, dentro da pasta extraída
do ZIP. Substitua `/caminho/para/projeto-ecommerce` pelo local onde o extraiu:

```sh
set -e
cd /caminho/para/projeto-ecommerce/topicos2-backend
export KEYCLOAK_HOME="$HOME/Applications/keycloak-26.8.2"
test -x "$KEYCLOAK_HOME/bin/kc.sh"

SECRET_DIR="$HOME/Library/Application Support/ecommerce-keycloak"
mkdir -p "$SECRET_DIR" "$KEYCLOAK_HOME/data/import"
chmod 700 "$SECRET_DIR"
umask 077

if [ ! -f "$SECRET_DIR/client-secret" ]; then
  openssl rand -base64 32 | tr '+/' '-_' | tr -d '=\n' > "$SECRET_DIR/client-secret"
fi
CLIENT_SECRET="$(cat "$SECRET_DIR/client-secret")"
sed "s/__KEYCLOAK_CLIENT_SECRET__/$CLIENT_SECRET/g" \
  src/main/resources/keycloak/ecommerce-realm.json \
  > "$KEYCLOAK_HOME/data/import/ecommerce-realm.json"
chmod 600 "$SECRET_DIR/client-secret" "$KEYCLOAK_HOME/data/import/ecommerce-realm.json"
```

No mesmo Terminal, informe as credenciais administrativas iniciais e inicie o
Keycloak. Ele fica em execução na porta 8180; mantenha esse Terminal aberto:

```sh
printf 'Usuário administrador inicial do Keycloak: '
read -r KC_BOOTSTRAP_ADMIN_USERNAME
printf 'Senha do administrador inicial do Keycloak: '
read -rs KC_BOOTSTRAP_ADMIN_PASSWORD
printf '\n'
export KC_BOOTSTRAP_ADMIN_USERNAME KC_BOOTSTRAP_ADMIN_PASSWORD

"$KEYCLOAK_HOME/bin/kc.sh" start-dev --http-port=8180 --import-realm
```

Em outro Terminal, entre novamente na pasta `topicos2-backend`, defina o
caminho do Keycloak e carregue o segredo criado acima. O bloco seguinte
configura o client, concede à conta de serviço a permissão necessária para
cadastrar usuários e cria a conta inicial `ADMIN`:

```sh
set -e
cd /caminho/para/projeto-ecommerce/topicos2-backend
export KEYCLOAK_HOME="$HOME/Applications/keycloak-26.8.2"
SECRET_FILE="$HOME/Library/Application Support/ecommerce-keycloak/client-secret"
test -s "$SECRET_FILE"
export KEYCLOAK_CLIENT_SECRET="$(cat "$SECRET_FILE")"
KCADM="$KEYCLOAK_HOME/bin/kcadm.sh"

printf 'Usuário administrador inicial do Keycloak: '
read -r KC_BOOTSTRAP_ADMIN_USERNAME
printf 'Senha do administrador inicial do Keycloak: '
read -rs KC_BOOTSTRAP_ADMIN_PASSWORD
printf '\n'
"$KCADM" config credentials --server http://localhost:8180 --realm master \
  --user "$KC_BOOTSTRAP_ADMIN_USERNAME" --password "$KC_BOOTSTRAP_ADMIN_PASSWORD"

CLIENT_ID="$("$KCADM" get clients -r ecommerce -q 'clientId=ecommerce-backend' | jq -r '.[0].id // empty')"
if [ -z "$CLIENT_ID" ]; then
  echo "Client ecommerce-backend não encontrado no realm ecommerce." >&2
  exit 1
fi
"$KCADM" update "clients/$CLIENT_ID" -r ecommerce \
  -s "secret=$KEYCLOAK_CLIENT_SECRET" \
  -s directAccessGrantsEnabled=true \
  -s standardFlowEnabled=false

ADMIN_SCOPE_ID="$("$KCADM" get client-scopes -r ecommerce | jq -r '.[] | select(.name == "kc-admin-api") | .id' | head -n 1)"
if [ -z "$ADMIN_SCOPE_ID" ]; then
  echo "Escopo kc-admin-api não encontrado. Use Keycloak 26.8.2 ou superior." >&2
  exit 1
fi
if ! "$KCADM" get "clients/$CLIENT_ID/default-client-scopes" -r ecommerce \
  | jq -e 'any(.[]; .name == "kc-admin-api")' >/dev/null; then
  SCOPE_UPDATE_STATUS=0
  "$KCADM" update "clients/$CLIENT_ID/default-client-scopes/$ADMIN_SCOPE_ID" \
    -r ecommerce || SCOPE_UPDATE_STATUS=$?
  if ! "$KCADM" get "clients/$CLIENT_ID/default-client-scopes" -r ecommerce \
    | jq -e 'any(.[]; .name == "kc-admin-api")' >/dev/null; then
    echo "Não foi possível associar o escopo kc-admin-api (kcadm: $SCOPE_UPDATE_STATUS)." >&2
    exit 1
  fi
fi

SERVICE_ACCOUNT="service-account-ecommerce-backend"
SERVICE_ACCOUNT_ID="$("$KCADM" get users -r ecommerce -q "username=$SERVICE_ACCOUNT" | jq -r '.[0].id // empty')"
MANAGEMENT_CLIENT_ID="$("$KCADM" get clients -r ecommerce -q 'clientId=realm-management' | jq -r '.[0].id // empty')"
if [ -z "$SERVICE_ACCOUNT_ID" ] || [ -z "$MANAGEMENT_CLIENT_ID" ]; then
  echo "Conta de serviço ou client realm-management não encontrado." >&2
  exit 1
fi
if ! "$KCADM" get "users/$SERVICE_ACCOUNT_ID/role-mappings/clients/$MANAGEMENT_CLIENT_ID" \
  -r ecommerce | jq -e 'any(.[]; .name == "manage-users")' >/dev/null; then
  "$KCADM" add-roles -r ecommerce --uusername "$SERVICE_ACCOUNT" \
    --cclientid realm-management --rolename manage-users
fi

ADMIN_EMAIL="admin@exemplo.com"
ADMIN_ID="$("$KCADM" get users -r ecommerce -q "username=$ADMIN_EMAIL" \
  | jq -r --arg username "$ADMIN_EMAIL" '.[] | select(.username == $username) | .id' | head -n 1)"
if [ -z "$ADMIN_ID" ]; then
  "$KCADM" create users -r ecommerce \
    -s "username=$ADMIN_EMAIL" -s "email=$ADMIN_EMAIL" \
    -s enabled=true -s emailVerified=true \
    -s firstName=Administrador -s lastName=Administrador
  printf 'Crie a senha da conta ADMIN %s: ' "$ADMIN_EMAIL"
  read -rs ADMIN_PASSWORD
  printf '\n'
  "$KCADM" set-password -r ecommerce --username "$ADMIN_EMAIL" \
    --new-password "$ADMIN_PASSWORD"
  ADMIN_ID="$("$KCADM" get users -r ecommerce -q "username=$ADMIN_EMAIL" \
    | jq -r --arg username "$ADMIN_EMAIL" '.[] | select(.username == $username) | .id' | head -n 1)"
  if [ -z "$ADMIN_ID" ]; then
    echo "Não foi possível localizar a conta ADMIN criada." >&2
    exit 1
  fi
fi
"$KCADM" update "users/$ADMIN_ID" -r ecommerce \
  -s firstName=Administrador -s lastName=Administrador -s 'requiredActions=[]'
if ! "$KCADM" get "users/$ADMIN_ID/role-mappings/realm" -r ecommerce \
  | jq -e 'any(.[]; .name == "ADMIN")' >/dev/null; then
  "$KCADM" add-roles -r ecommerce --uusername "$ADMIN_EMAIL" --rolename ADMIN
fi
unset KC_BOOTSTRAP_ADMIN_PASSWORD ADMIN_PASSWORD
echo "$ADMIN_EMAIL está configurado com o papel ADMIN."
```

Se a conta ADMIN já existir, o bloco preserva a senha atual e garante o papel
`ADMIN`, atualizando também o perfil e removendo ações obrigatórias pendentes.
Para criar uma conta diferente, altere `ADMIN_EMAIL` antes de executar.

### Inicie o armazenamento de imagens

Na primeira execução, baixe e inicie o SeaweedFS oficial. O comando escolhe o
arquivo correto para Apple Silicon (`arm64`, por exemplo, M1/M2/M3/M4) ou Mac
Intel (`x86_64`) e valida seu SHA-256 antes de executá-lo:

```sh
VERSION=4.54
case "$(uname -m)" in
  arm64)
    ASSET=darwin_arm64.tar.gz
    SHA256=cba792274d5881fb3453291c3af53380c513e80e37aea29a2a25d20333eff325
    ;;
  x86_64)
    ASSET=darwin_amd64.tar.gz
    SHA256=c6a5129a2eb4d2c4e441c6e61dec7e1f2b822dcca9fd20dbe271c395a7b47d06
    ;;
  *)
    echo "Arquitetura macOS não suportada: $(uname -m)"
    exit 1
    ;;
esac

SEAWEED_HOME="$HOME/Library/Application Support/SeaweedFS/$VERSION"
SEAWEED_DATA="$HOME/Library/Application Support/SeaweedFS/data"
ARCHIVE="$TMPDIR/$ASSET"
mkdir -p "$SEAWEED_HOME" "$SEAWEED_DATA"

curl -fL "https://github.com/seaweedfs/seaweedfs/releases/download/$VERSION/$ASSET" -o "$ARCHIVE"
echo "$SHA256  $ARCHIVE" | shasum -a 256 -c -
tar -xzf "$ARCHIVE" -C "$SEAWEED_HOME"
chmod +x "$SEAWEED_HOME/weed"
rm "$ARCHIVE"

AWS_ACCESS_KEY_ID=admin AWS_SECRET_ACCESS_KEY=secret \
  "$SEAWEED_HOME/weed" mini \
  "-dir=$SEAWEED_DATA" -s3.port=8333 -bucket=car-images
```

Mantenha esse Terminal aberto enquanto estiver usando o site. O armazenamento
S3 estará disponível em `http://localhost:8333`, e os arquivos persistirão em
`~/Library/Application Support/SeaweedFS/data`.

### Inicie o backend

Abra outro Terminal, entre na pasta `topicos2-backend` extraída do ZIP e
carregue o segredo do client Keycloak antes de iniciar:

```sh
test -s "$HOME/Library/Application Support/ecommerce-keycloak/client-secret"
export KEYCLOAK_CLIENT_SECRET="$(cat "$HOME/Library/Application Support/ecommerce-keycloak/client-secret")"
chmod +x ./mvnw
./mvnw quarkus:dev
```

O `chmod` é necessário porque o arquivo do Maven Wrapper pode não manter a
permissão de execução ao extrair o ZIP. Quando iniciar, a API estará em
`http://localhost:8080`. Mantenha esse Terminal aberto.

### Inicie o frontend

Abra um terceiro Terminal, entre na pasta `frontend-tp2` extraída do ZIP e
execute:

```sh
npm ci
npm start
```

Abra `http://localhost:4200` no navegador.

## Encerrar

No Windows ou macOS, pressione Ctrl+C nos terminais do frontend, backend,
SeaweedFS e Keycloak.

## Problemas comuns

- **Conexão recusada na porta 8333:** confira se o SeaweedFS continua rodando no
  primeiro terminal antes de iniciar o backend.
- **Falha de conexão com PostgreSQL:** confira se o serviço está ativo e se o
  banco, usuário, senha e porta correspondem à configuração acima.
- **Porta em uso:** as portas padrão são `5432` (PostgreSQL), `8333`
  (armazenamento), `8080` (backend) e `4200` (frontend). Feche a aplicação que
  estiver usando a porta necessária.
- **Erro de propriedade ao configurar o client Keycloak**
  (`secret` ou `directAccessGrantsEnabled`): no Windows, execute novamente
  `configure-keycloak.ps1` com o mesmo administrador inicial. No macOS, repita
  os comandos de configuração do Keycloak desta seção. O segredo local é
  preservado no diretório `ecommerce-keycloak` do usuário.
- **Login informa “Account is not fully set up”:** execute novamente
  `configure-keycloak.ps1` no Windows ou repita a configuração pela CLI no
  macOS; confirme que a conta tem nome, sobrenome e nenhuma ação obrigatória
  pendente.
- **Cadastro retorna 503 e o backend registra HTTP 401 do Keycloak:** execute
  novamente a configuração do Keycloak apropriada ao sistema. Ela associa o
  escopo `kc-admin-api` exigido pela Admin REST API no Keycloak 26.8.2 ou
  superior. Depois, reinicie o backend para obter um token atualizado.
- **Comando `npm` não encontrado:** instale Node.js e abra um novo terminal.
### RecuperaÃ§Ã£o de senha

O login possui o link **Esqueci minha senha**, que chama `POST /auth/forgot-password`. Para o Keycloak enviar o link por e-mail, configure no `.env` um SMTP:

```env
KEYCLOAK_SMTP_HOST=smtp.exemplo.com
KEYCLOAK_SMTP_PORT=587
KEYCLOAK_SMTP_FROM=no-reply@exemplo.com
KEYCLOAK_SMTP_FROM_DISPLAY_NAME=Velocity
KEYCLOAK_SMTP_USER=no-reply@exemplo.com
KEYCLOAK_SMTP_PASSWORD=nao-versione-esta-senha
KEYCLOAK_SMTP_AUTH=true
KEYCLOAK_SMTP_STARTTLS=true
KEYCLOAK_SMTP_SSL=false
```

Depois reinicie o bootstrap e o backend:

```powershell
docker compose --env-file .env up -d --force-recreate keycloak-bootstrap backend nginx
```

Sem SMTP configurado, o e-mail nÃ£o serÃ¡ entregue.
Para que o link de recuperacao recebido por e-mail funcione, mantenha `PUBLIC_BASE_URL` com a origem acessivel pelo navegador (por exemplo, `http://localhost`). O Nginx encaminha as rotas `/realms/*` e `/resources/*` ao Keycloak sem publicar diretamente a porta interna do servico.
