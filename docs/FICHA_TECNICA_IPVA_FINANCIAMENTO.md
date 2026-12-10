# Ficha Técnica, Opcionais, IPVA e Simulador de Financiamento

Documentação das melhorias implementadas no catálogo de veículos, no cálculo de custo de posse (IPVA e despesas mensais) e na simulação de financiamento (Price e SAC).

## Visão geral

O módulo amplia a entidade `Carro` com atributos completos de concessionária, adiciona o cadastro relacional de `Opcional`, estende `Estado` com parâmetros fiscais de IPVA e disponibiliza endpoints públicos de consulta para a página de detalhes do frontend.

## Alterações no banco de dados

Aplicadas pela migration Flyway [`V2__ficha_tecnica_opcionais_ipva.sql`](../topicos2-backend/src/main/resources/db/migration/V2__ficha_tecnica_opcionais_ipva.sql) (perfil `prod`/Docker) e espelhadas em [`import.sql`](../topicos2-backend/src/main/resources/import.sql) (perfis `dev`/`test`):

- **`carro`**: novas colunas opcionais `versao`, `preco_anterior`, `cambio`, `combustivel`, `ano_fabricacao`, `ano_modelo`, `quilometragem`, `portas`, `consumo_medio_kml`, `garantia` e `descricao`.
- **`opcional`** e **`carro_opcional`**: relação `N:N` entre veículos e equipamentos opcionais (14 itens padrão pré-cadastrados).
- **`estado`**: novas colunas `aliquota_ipva` (padrão `3.00%`), `anos_isencao_ipva` (padrão `15`), `isento_eletrico` (padrão `false`) e `taxa_licenciamento` (padrão `R$ 150,00`), com dados iniciais para `TO`, `GO`, `DF`, `SP` e `MG`.
- **Dados de exemplo**: os 7 veículos iniciais (`Corolla`, `Civic`, `Onix`, `HB20`, `Argo`, `Kicks` e `Kwid`) receberam ficha técnica completa, opcionais, garantia, descrição e preços de mercado (incluindo preços promocionais `de / por`).

## Novos endpoints da API

### 1. Opcionais (`/opcionais`)

| Método | Rota | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/opcionais` | Público (`@PermitAll`) | Lista todos os opcionais ordenados por nome |
| `GET` | `/opcionais/{id}` | Público (`@PermitAll`) | Consulta um opcional por ID |
| `POST` | `/opcionais` | `ADMIN` | Cadastra novo opcional (nome único sem distinção de caixa) |
| `PUT` | `/opcionais/{id}` | `ADMIN` | Atualiza nome do opcional |
| `DELETE` | `/opcionais/{id}` | `ADMIN` | Remove opcional |

### 2. Alíquotas públicas de IPVA (`/ipva`)

| Método | Rota | Acesso | Descrição |
| --- | --- | --- | --- |
| `GET` | `/ipva/estados` | Público (`@PermitAll`) | Lista estados com `aliquotaIpva`, `anosIsencaoIpva`, `isentoEletrico` e `taxaLicenciamento` (mantém `/estados` restrito a `ADMIN`) |

### 3. Veículos similares, custos e financiamento (`/carros`)

| Método | Rota | Acesso | Parâmetros de consulta |
| --- | --- | --- | --- |
| `GET` | `/carros/{id}/similares` | Público (`@PermitAll`) | `limit` (padrão `4`, máximo `12`) — prioriza veículos `DISPONIVEL` da mesma categoria e exclui o próprio carro |
| `GET` | `/carros/{id}/custos` | Público (`@PermitAll`) | `estadoId` (padrão `TO`), `kmMes` (padrão `1000`, `0..20000`), `precoCombustivel` (opcional; usa referência do combustível) |
| `GET` | `/carros/{id}/simulacao-financiamento` | Público (`@PermitAll`) | `entrada` (padrão `20%`), `parcelas` (padrão `48`, `1..72`), `taxaMensal` (padrão `1.49`, `0..15`), `sistema` (`PRICE` ou `SAC`) |

## Regras de cálculo (`CarroFinanceiroService`)

- **IPVA e isenção**:
  - Veículos com `combustivel = ELETRICO` em estado com `isentoEletrico = true` são isentos (`R$ 0,00`).
  - Veículos cujo `anoAtual - anoFabricacao >= anosIsencaoIpva` do estado são isentos (`R$ 0,00`).
  - Caso contrário, `ipvaAnual = preco * (aliquotaIpva / 100)`, exibindo também cota única com 10% de desconto (`ipvaAVistaComDesconto`) e parcelamentos em `3x` e `10x`.
- **Custo mensal estimado**:
  - Soma de `ipvaAnual / 12` + `taxaLicenciamento / 12` + seguro estimado por categoria (`SUV`/`Picape` `4,5%`, `Sedan` `4,2%`, demais `3,8%` ao ano ÷ 12) + combustível mensal (`(kmMes / consumoMedioKmL) * precoCombustivel`).
- **Simulação de financiamento**:
  - **PRICE**: parcelas fixas calculadas com `BigDecimal` (`PMT = PV * [i(1+i)^n / ((1+i)^n - 1)]`).
  - **SAC**: amortização constante (`PV / n`), retornando primeira parcela (maior), última parcela (menor) e soma exata dos juros (`PV * i * (n + 1) / 2`).
  - Suporta taxa `0%` (sem juros) e rejeita com HTTP `400` entradas maiores ou iguais ao preço do veículo ou sistemas inválidos.

## Validações e retrocompatibilidade

- Todos os novos campos em `CarroRequestDTO` e `EstadoRequestDTO` são opcionais/anuláveis para preservar 100% de compatibilidade com chamadas e testes anteriores.
- Quando informados:
  - `precoAnterior` deve ser estritamente maior que `preco`.
  - `anoModelo` não pode ser menor que `anoFabricacao`.
  - Todos os IDs em `opcionaisIds` devem existir na tabela `opcional`.
- Adicionado [`.gitattributes`](../.gitattributes) padronizando `eol=lf` (especialmente `*.sh`) para evitar erros de quebra de linha (`CRLF`/`^M`) em containers Linux ao clonar o projeto no Windows.

## Testes automatizados

- [`CarroFinanceiroServiceTest.java`](../topicos2-backend/src/test/java/br/unitins/service/CarroFinanceiroServiceTest.java): cobre cálculo de IPVA/custo mensal, isenção por idade e veículo elétrico, financiamento Price/SAC e validações de entrada.
- Execução isolada:

```sh
cd topicos2-backend
./mvnw -B test -Dtest=CarroFinanceiroServiceTest
```
