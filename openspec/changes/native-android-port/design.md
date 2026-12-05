# Design

## Context

- **Origem** (somente leitura): `D:\code\kitnetapp` — Expo SDK 56, RN 0.85, Expo Router, React Native Paper (MD3), Zustand, Drizzle + expo-sqlite, Dinero.js, expo-print/expo-sharing. Cerca de 4,9 mil linhas em `app/` e `src/`. A especificação de comportamento está nas specs desta change; o código original é a referência para detalhes de layout, textos e cores.
- **Destino**: `MyApplication` — template recém-criado com AGP 9.5.3 (Kotlin embutido), Gradle 9.6, compileSdk/targetSdk 37, minSdk 28, sem nenhuma Activity e sem código Kotlin. Dependências atuais: AppCompat + Material Components (serão substituídas).
- Decisões já tomadas com o usuário: **Jetpack Compose** e **app novo sem migração de dados**.
- Rotas mortas no original: `app/(tabs)/new.tsx` e `app/edit/[id].tsx` não são acessadas por nenhum `router.push`/`replace`. Não serão portadas; o fluxo real é Início → Editar mês → Histórico.

### Mapa do código original → destino

Antes de implementar cada parte, ler o(s) arquivo(s) original(is) da linha correspondente.

| Original (`D:\code\kitnetapp`) | Destino nativo |
|---|---|
| `src/types/index.ts` | `domain/model` (UtilityType, Entry, SplitResult, AppSettings) |
| `src/utils/money.ts`, `src/engine/split.ts`, `src/engine/split.test.ts` | `domain/split` (Money em centavos, SplitCalculator) + testes JUnit |
| `src/engine/validations.ts` | `domain/validation` (parsers + EntryValidator) |
| `src/utils/format.ts`, `src/utils/entries.ts` | `domain/format`, `domain/period` |
| `src/db/schema.ts`, `src/db/migrations/*.sql`, `src/db/entries.ts`, `src/db/settings.ts` | `data/` (Room entities, DAOs, repositórios) |
| `src/store/*.ts`, `src/hooks/useSplit.ts` | ViewModels (`ui/*ViewModel`) |
| `src/theme/index.ts` | `ui/theme` (cores, tipografia Inter, shapes) |
| `src/components/EntryForm.tsx`, `SplitPreviewCard.tsx`, `RatioBar.tsx`, `LaunchFormCard.tsx`, `UtilityTypeToggle.tsx` | `ui/entry` (EntryForm composable e prévia) |
| `src/components/MonthPicker.tsx` | `ui/components/MonthPicker` |
| `src/components/MonthGroup.tsx`, `src/utils/monthActions.ts` | `ui/components/MonthCard`, `MonthActionsDialog` |
| `src/components/CollapsibleLaunchHeader.tsx`, `src/hooks/useCollapsibleHeader.ts`, `HeaderGeometryBackground.tsx`, `app/(tabs)/index.tsx` | `ui/home` (HomeScreen) |
| `app/(tabs)/history.tsx` | `ui/history` (HistoryScreen) |
| `app/edit-month/[key].tsx` | `ui/editmonth` (EditMonthScreen) |
| `src/utils/monthSummary.ts`, `shareMonthSummary.ts`, `shareMonthSummaryHtml.ts`, `examples/resumo-exemplo.pdf` | `share/` (MonthSummaryBuilder, PdfRenderer, ShareLauncher) |
| `app/_layout.tsx`, `src/utils/androidSystemBars.ts`, `safeArea.ts` | `MainActivity` + `AppNavHost` (edge-to-edge) |

## Goals / Non-Goals

**Goals:**
- Paridade de comportamento com o app Expo para tudo o que está nas specs.
- Domínio em Kotlin puro (sem dependência de Android) e coberto por testes JUnit locais, incluindo os casos de `split.test.ts`.
- Um único módulo `:app`, arquitetura simples (UI → ViewModel → Repository → Room).

**Non-Goals:**
- Reproduzir pixel a pixel a animação do header colapsável do Reanimated; basta um header que colapsa ao rolar com comportamento equivalente.
- Modularização, Hilt/Koin, tema escuro, localização além de pt-BR, testes de UI instrumentados completos.

## Decisions

1. **Dinheiro como `Long` em centavos** em vez de `BigDecimal` ou de portar o Dinero.js. A conversão de valores decimais é `round(valor × 100)`. A divisão proporcional arredonda as partes para baixo, em centavos inteiros, e os centavos que sobram vão primeiro para a kitnet, depois para a casa. Pesos decimais de consumo são escalados por 10^casas, igual a `consumptionRatios`. A taxa é dividida 50/50, e o centavo ímpar fica com a kitnet. **Divergência consciente do original:** o Dinero 2.0.2 dá a sobra ao maior peso e, com pesos decimais, devolve partes com fração de centavo (caso B: kitnet 237,569). A regra aqui segue a spec `bill-split`: centavos exatos e soma igual à fatura. Os valores exibidos coincidem com o original nos casos testados; em casos raros pode haver diferença de R$ 0,01, o que o roteiro de paridade (10.2) deve aceitar. Os valores exibidos e persistidos usam `Double` só nas bordas (Room e UI). *Alternativa*: `BigDecimal`. É mais pesado e não resolve sozinho a regra de distribuir os centavos que sobram.

2. **Room + KSP** para o schema `entries`/`settings`. O schema fica igual ao da migração Drizzle consolidada (0000 + 0001): colunas `REAL` para valores e índice único `(type, month, year)`. Esse índice é novo; no original a unicidade só era garantida na validação. `settings` continua como chave/valor (`lastFeeEnergy`, `lastFeeWater`). *Alternativa*: DataStore para settings. Seriam duas tecnologias de persistência por causa de duas chaves; ficou descartado.

3. **Compose + Material 3 + Navigation Compose**, uma `MainActivity` (`ComponentActivity`, `enableEdgeToEdge`). As rotas são `home`, `history` e `editMonth/{year}/{month}`. O mês é guardado com índice 0 a 11, como no original. Isso fica restrito ao domínio; a UI formata para 1 a 12 só onde for exibido.

4. **Estado**: um `EntriesRepository` expõe `Flow<List<Entry>>` vindo do DAO. Os ViewModels combinam esse fluxo com o estado local do formulário em `StateFlow`. A prévia de rateio é derivada do estado do formulário a cada mudança, o equivalente ao `useSplit`. DI manual por meio de um `AppContainer` criado na `Application`. *Alternativa*: Hilt. Para três telas é exagero.

5. **PDF com `android.graphics.pdf.PdfDocument` + `Canvas`** desenhando o layout A4 (595×842 pt) que hoje está em `shareMonthSummaryHtml.ts`: cabeçalho, duas seções com cor de destaque e o bloco de resumo escuro. *Alternativa*: `WebView` + `PrintManager`. Não gera um arquivo silenciosamente e exige interação de impressão. O arquivo vai para `cacheDir/shared/` e é exposto por `FileProvider`, com `Intent.ACTION_SEND` + `createChooser`.

6. **Correção intencional no PDF**: no original, as linhas "Valor proporcional" (`ratio × amountBeforeFee`, sem arredondar) e "Taxa ÷ 2" (`fee/2`) podiam não somar o subtotal por diferença de 1 centavo. No nativo, essas linhas usam as partes exatas do rateio (parte kitnet/casa e metades da taxa já alocadas), conforme a spec `month-summary-sharing`.

7. **Formatação pt-BR** com `NumberFormat.getCurrencyInstance(Locale("pt","BR"))` e nomes de meses fixos em português, iguais a `format.ts`. Isso evita depender do locale do aparelho. A máscara monetária replica `maskMoneyInput`.

8. **Identidade do app**: `namespace` e `applicationId` passam a ser `com.igoroliveiradev.consumo`. Não é o mesmo package do app Expo (`com.igoroliveiradev.controledeconsumo`), então os dois apps podem coexistir no aparelho. O nome exibido continua "Controle de consumo". Os ícones adaptativos são copiados de `kitnetapp/assets`. A fonte Inter vai em `res/font`, baixada do Google Fonts (licença OFL).

9. **Tela inicial**: o header contém o seletor de mês e os cartões Energia/Água. Ao escolher um tipo, o formulário abre no lugar dos cartões, com botão de voltar e tratamento do botão "voltar" do sistema via `BackHandler`. Abaixo fica a lista "HISTÓRICO". O efeito de colapsar o header usa `nestedScroll` / `LargeTopAppBar`-like e fica travado expandido enquanto o formulário está aberto, como o `lockCollapse` do original.

## Risks / Trade-offs

- [Distribuição dos centavos que sobram divergir do Dinero] → testes JUnit com os casos do `split.test.ts`, mais casos de taxa com centavo ímpar e consumos decimais, comparados com valores obtidos rodando o original (`npm run test:split` no kitnetapp).
- [Compatibilidade KSP/Room/Compose compiler com AGP 9.5 e o Kotlin embutido] → fixar versões compatíveis no `libs.versions.toml` e validar com `gradlew assembleDebug` logo na primeira tarefa, antes de escrever as telas.
- [Layout do PDF feito à mão no Canvas é trabalhoso e frágil] → isolar o desenho num renderer com helpers de tabela; comparar visualmente com `examples/resumo-exemplo.pdf`.
- [Índice único novo pode rejeitar inserção numa condição de corrida] → a validação continua checando duplicados antes de salvar; o DAO usa `OnConflictStrategy.ABORT` e o erro vira a mensagem de duplicado.
- [Usuários do app Expo perdem o histórico ao trocar de app] → aceito pelo usuário; os apps coexistem e a importação fica para uma change futura.

## Migration Plan

Não há migração de dados. O app nativo é instalado lado a lado com o Expo. O rollback consiste em desinstalar o app nativo. O repositório `kitnetapp` não é alterado.
