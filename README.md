# Consumo da Lavadora

Aplicação Java Web desenvolvida para calcular e analisar o consumo energético anual de uma lavadora de roupas, com processamento no servidor utilizando apenas a biblioteca padrão do Java.

## Acesso à aplicação

- **Endereço público (Render):** https://consumo-lavadora-gdip.onrender.com

> Observação: no plano gratuito do Render, a instância entra em suspensão após períodos de inatividade e pode levar cerca de 50 segundos para responder na primeira requisição.

## Objetivo acadêmico

Projeto elaborado como Atividade Prática Final da disciplina **Programação Java para Web**, com foco na construção de uma aplicação web completa em Java puro (sem frameworks externos ou banco de dados), aplicando boas práticas de validação de entrada, precisão decimal, separação de responsabilidades e preparo para implantação em contêiner.

## Funcionalidades

- Campo editável para identificação do aluno (com suporte a acentuação e escape de HTML).
- Entrada dos 12 meses do ano com consumo mensal em kWh.
- Aceitação de números inteiros e decimais, com vírgula ou ponto como separador decimal.
- Tarifa de energia editável, pré-preenchida com a tarifa padrão de R$ 0,94461/kWh.
- Cálculo no servidor Java utilizando `BigDecimal` para preservar a precisão decimal.
- Exibição do consumo energético anual total (em kWh) e do gasto anual estimado (em reais, no formato monetário brasileiro).
- Identificação do maior e do menor consumo mensal, incluindo tratamento de empates (exibição de todos os meses empatados).
- Validação de campos obrigatórios e rejeição de valores negativos ou inválidos.
- Botão para calcular e opção para limpar o formulário.
- Interface minimalista, responsiva e compatível com dispositivos móveis.
- Nenhum armazenamento de dados pessoais dos usuários.

## Tecnologias utilizadas

- **Java 21** (compatível com execução local em JDK 17+ e imagem Docker com Eclipse Temurin 21)
- **Servidor HTTP nativo do Java** (`com.sun.net.httpserver.HttpServer`)
- **HTML5** e **CSS3**
- **Docker** (build multi-stage e execução sem privilégios administrativos)

## Estrutura de diretórios

```text
consumo-lavadora/
├── ConsumoLavadora.java
├── Dockerfile
├── README.md
├── .gitignore
├── .dockerignore
├── iniciar.bat
└── web/
    ├── index.html
    └── style.css
```

- `ConsumoLavadora.java`: servidor HTTP, roteamento, validações, cálculos com `BigDecimal` e renderização da resposta.
- `web/index.html`: estrutura da interface e do formulário.
- `web/style.css`: identidade visual, layout e responsividade.
- `Dockerfile`: compilação em UTF-8 e execução em ambiente Java 21 sem privilégios administrativos.
- `iniciar.bat`: inicialização rápida no Windows.
- `README.md`: documentação técnica e instruções de uso.

## Explicação dos cálculos

Todos os cálculos são executados no servidor Java com `java.math.BigDecimal`:

1. **Consumo anual (kWh)**: soma dos 12 valores mensais informados.
2. **Gasto anual estimado (R$)**: multiplicação do consumo anual pela tarifa informada (`R$/kWh`), com arredondamento `RoundingMode.HALF_UP` para 2 casas decimais e formatação no padrão monetário brasileiro (`pt-BR`).
3. **Maior e menor consumo**: comparação numérica entre os 12 meses. Quando há empate, todos os meses com o respectivo valor extremo são listados.

## Referência tarifária utilizada

A aplicação utiliza como valor inicial editável a tarifa residencial convencional de referência da **RGE (RS)**:

- **Valor padrão**: R$ 0,94461/kWh (TE + TUSD)
- **Vigência**: 19/06/2026 a 18/06/2027
- **Base normativa**: Resolução Homologatória ANEEL nº 3.590/2026
- **Observação**: a estimativa não inclui tributos (ICMS, PIS/COFINS), bandeiras tarifárias, contribuição de iluminação pública ou reajustes ao longo do ano.

Fontes consultadas:
- ANEEL: https://www.gov.br/aneel/pt-br/centrais-de-conteudos/relatorios-e-indicadores/tarifas-e-informacoes-economico-financeiras
- Referência RGE: https://calculakwh.com.br/artigos/valor-do-kwh-rge/

## Pré-requisitos

- **Execução local**: JDK 17 ou superior instalado e configurado no `PATH` (recomendado JDK 21).
- **Execução em contêiner (opcional)**: Docker instalado.

## Execução local no Windows

1. Acesse a pasta do projeto.
2. Execute o arquivo `iniciar.bat`.
3. Abra o navegador em `http://localhost:8080`.

## Execução pelo terminal

### Execução direta (arquivo-fonte)

No diretório raiz do projeto:

```bash
java --add-modules jdk.httpserver ConsumoLavadora.java
```

### Compilação e execução

```bash
javac -encoding UTF-8 --add-modules jdk.httpserver ConsumoLavadora.java
java --add-modules jdk.httpserver ConsumoLavadora
```

Por padrão, o servidor inicia em `127.0.0.1` na porta `8080`. É possível sobrescrever o endereço e a porta utilizando as variáveis de ambiente `HOST` e `PORT`.

## Execução com Docker

A imagem utiliza `eclipse-temurin:21-jdk` na etapa de compilação (em UTF-8) e `eclipse-temurin:21-jre` na execução, com `HOST=0.0.0.0`, leitura automática da variável `PORT` (padrão `8080`) e usuário não privilegiado (`USER 10001`).

```bash
docker build -t consumo-lavadora .
docker run --rm -p 8080:8080 consumo-lavadora
```

Para testar em outra porta:

```bash
docker run --rm -e PORT=10000 -p 10000:10000 consumo-lavadora
```

O repositório está preparado para implantação via Docker no Render, mantendo o `Dockerfile` na raiz e o código na branch `main`.

## Exemplos de utilização

### Exemplo padrão

Consumo mensal informado (em kWh) com a tarifa padrão de `R$ 0,94461/kWh`:

| Mês | Consumo (kWh) |
| --- | ---: |
| Janeiro | 30 |
| Fevereiro | 28 |
| Março | 25 |
| Abril | 22 |
| Maio | 20 |
| Junho | 18 |
| Julho | 17 |
| Agosto | 19 |
| Setembro | 21 |
| Outubro | 23 |
| Novembro | 26 |
| Dezembro | 32 |

**Resultados esperados:**

- **Consumo total**: 281 kWh
- **Gasto estimado**: R$ 265,44
- **Maior consumo**: Dezembro (32 kWh)
- **Menor consumo**: Julho (17 kWh)

## Autor

**Steylon Tiago Silva**
