# Proposal

## Why

O app "Controle de consumo" (repo `kitnetapp`, Expo SDK 56 / React Native 0.85) divide as contas de energia e água entre a casa principal e a kitnet. Ele depende de uma pilha grande (Expo Router, Reanimated, Paper, Drizzle, Dinero.js, expo-print, patches no gradle plugin) para um app simples, de uma tela só e totalmente offline. Reescrevê-lo nativamente em Kotlin + Jetpack Compose neste projeto Android elimina essa camada, reduz o APK e o tempo de build, e deixa o domínio (cálculo de rateio) testável com JUnit puro.

## What Changes

- Transformar o template vazio `MyApplication` (sem Activity, só AppCompat/Material) num app Compose com Material 3, uma `MainActivity` e navegação entre telas.
- Portar o motor de rateio (`calcSplit`) para Kotlin usando aritmética em centavos (`Long`), preservando exatamente as regras atuais: taxa de serviço deduzida antes da proporção, taxa dividida 50/50, e `kitnet + casa == valor da fatura` ao centavo.
- Portar as validações do formulário e o parsing de valores em BRL / leituras decimais, com as mesmas mensagens de erro em português.
- Persistência local com Room: tabelas `entries` e `settings` equivalentes ao schema Drizzle atual; um lançamento por tipo (energia/água) por mês.
- Formulário de lançamento com pré-preenchimento (última taxa de serviço por tipo e leitura anterior da kitnet vinda do mês anterior), prévia ao vivo da divisão e botão de excluir na edição.
- Tela inicial com seletor de mês, escolha de tipo, banner do mês atual e últimos meses; tela de histórico completo paginado; tela "Editar mês".
- Geração do PDF "Demonstrativo de Rateio" (A4) e compartilhamento via Intent, a partir de um mês com energia e água completos.
- App novo e independente: novo `applicationId`, banco vazio, **sem** migração dos dados do app Expo (decisão do usuário; importação pode vir numa change futura).
- Fora de escopo: iOS, web, sincronização em nuvem, tema escuro, animação de header colapsável idêntica ao RN (será uma versão Compose equivalente, não pixel-perfect).

## Capabilities

### New Capabilities
- `bill-split`: cálculo do rateio de uma fatura entre kitnet e casa (proporção de consumo, dedução e divisão da taxa de serviço, arredondamento ao centavo) e as regras de validade dos valores de entrada.
- `utility-entries`: registro, edição e exclusão de lançamentos mensais de energia/água, unicidade por tipo+mês, validação do formulário, parsing de entradas em BRL/decimal e pré-preenchimento (última taxa, leitura anterior).
- `monthly-history`: agrupamento dos lançamentos por mês, status de completude (completo / falta água / falta energia), totais combinados kitnet/casa, banner do mês atual e histórico paginado.
- `month-summary-sharing`: geração do demonstrativo mensal em PDF (medição, rateio por conta, resumo a pagar) e compartilhamento com outros apps.

### Modified Capabilities
<!-- Nenhuma: o projeto ainda não tem specs. -->

## Impact

- **Código**: novo código Kotlin em `app/src/main/java/...` (hoje inexistente); `AndroidManifest.xml` ganha a `MainActivity` e um `FileProvider`; recursos de string/tema/ícone substituídos.
- **Build**: `gradle/libs.versions.toml` e `app/build.gradle.kts` ganham Compose (BOM, Material 3, Navigation), Lifecycle/ViewModel, Room + KSP, Coroutines e libs de teste; `namespace`/`applicationId` passam a ser definitivos.
- **Dependências removidas conceitualmente**: Dinero.js → `Long` centavos; Drizzle/expo-sqlite → Room; expo-print → `android.graphics.pdf.PdfDocument`; expo-sharing → `Intent.ACTION_SEND` + `FileProvider`.
- **Repositório Expo (`D:\code\kitnetapp`)**: apenas referência; não é alterado.
- **Usuários**: quem usa o app Expo continua com ele; o app nativo começa com histórico vazio.
