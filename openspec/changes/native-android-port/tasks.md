# Tasks

> Regra geral: cada grupo começa com a leitura dos arquivos originais em `D:\code\kitnetapp` indicados no mapa de `design.md`. O original é a fonte da verdade para textos, cores e casos-limite. Ele nunca é editado.

## 1. Setup do projeto (Compose, Room, identidade)

- [x] 1.1 Ler `kitnetapp/package.json`, `app.json` e `src/theme/index.ts` para levantar o nome, as cores e os assets; verificar que existe uma lista do que precisa ser trazido (ícones, fonte, cores)
- [x] 1.2 Atualizar `gradle/libs.versions.toml` e `app/build.gradle.kts` com: plugin Compose compiler, Compose BOM, Material 3, Activity Compose, Navigation Compose, Lifecycle ViewModel/Runtime Compose, Room (runtime, ktx, compiler via KSP), Coroutines e JUnit/coroutines-test. Remover AppCompat/Material Components. Verificar com `gradlew assembleDebug` sem erros
- [x] 1.3 Definir `namespace`/`applicationId` como `com.igoroliveiradev.consumo`, mover os testes de exemplo para o novo pacote e definir `app_name` = "Controle de consumo". Verificar com `gradlew assembleDebug` e com o nome do pacote no APK (`aapt dump badging` ou o Build Analyzer)
- [x] 1.4 Criar `ConsumoApplication` (com `AppContainer` vazio), `MainActivity` (`ComponentActivity` + `enableEdgeToEdge` + `setContent`) e registrá-las no `AndroidManifest.xml`. Verificar que o app instala e abre uma tela Compose em branco no emulador
- [x] 1.5 Copiar os ícones adaptativos de `kitnetapp/assets` (foreground, background, monochrome) para `res/mipmap-*`/`drawable` e adicionar a fonte Inter (400/500/600/700) em `res/font`. Verificar que o ícone aparece no launcher do emulador

## 2. Domínio: dinheiro e rateio (spec `bill-split`)

- [x] 2.1 Ler `src/types/index.ts`, `src/utils/money.ts`, `src/engine/split.ts` e `src/engine/split.test.ts`; rodar `npm run test:split` no kitnetapp e anotar os valores de saída dos casos A e B para usar como referência
- [x] 2.2 Criar os modelos `UtilityType`, `Entry`, `SplitInput`, `SplitResult` e `AppSettings` em `domain/model`. Verificar que compilam sem nenhum import `android.*`
- [x] 2.3 Implementar `Money` em centavos (`fromDecimal`, `toDecimal`, `allocate(weights)` com distribuição dos centavos que sobram igual ao Dinero, e escala de pesos decimais). Verificar com testes JUnit: allocate(5995,[1,1]) = [2998,2997]; pesos 55/32.5 escalados; soma das partes == total
- [x] 2.4 Implementar `SplitCalculator.calculate` e `calcKitnetConsumption`/`calcHouseConsumption` conforme a spec. Verificar com testes JUnit que portam os 4 casos de `split.test.ts`, mais os cenários da spec (kitnet > total, consumo 0, taxa com centavo ímpar), todos com kitnet + casa == fatura

## 3. Domínio: parsing, formatação e validação (spec `utility-entries`)

- [x] 3.1 Ler `src/engine/validations.ts`, `src/utils/format.ts` e `src/utils/entries.ts`
- [x] 3.2 (formatCurrency, formatConsumption, formatMonthYear e utilityLabel já estão em `domain/format/Formatters.kt`; falta o resto) Implementar `parseMoney`, `parseConsumption`, `maskMoneyInput`, `formatCurrency` (pt-BR fixo), `formatConsumption` (kWh/m³), `formatMonthYear` e `utilityLabel`. Verificar com testes JUnit: "43790" → "R$ 437,90"; "1.234,5" → 1234.5; "45.5" → 45.5; "0" → ""
- [x] 3.3 Implementar `getPreviousPeriod` e `getPreviousReadingForPeriod`. Verificar com testes JUnit cobrindo a virada Jan→Dez e leitura ≤ 0 → nula
- [x] 3.4 Implementar `EntryValidator.validate(values, existing, editingId)` com as mesmas mensagens em português do original e na mesma ordem. Verificar com testes JUnit para cada mensagem da spec, incluindo o duplicado e o caso de edição sem duplicado

## 4. Persistência (spec `utility-entries` — persistência e unicidade)

- [x] 4.1 Ler `src/db/schema.ts`, `src/db/migrations/*.sql`, `src/db/entries.ts`, `src/db/settings.ts` e `src/store/*.ts`
- [x] 4.2 Criar `EntryEntity` (tabela `entries`, índice único `type, month, year`), `SettingEntity` (`settings` key/value), os DAOs (`observeAll` ordenado por ano/mês desc, `getById`, `insert` ABORT, `update`, `delete`, `getSetting`/`upsert`) e `AppDatabase` versão 1. Verificar com `gradlew assembleDebug` (o KSP gera o código) e com o schema exportado em `app/schemas`
- [x] 4.3 Criar `EntriesRepository` (Flow de `Entry`, add/update/remove, geração de id `timestamp-random`) e `SettingsRepository` (`lastFee(type)`, `saveLastFee`), e ligar os dois no `AppContainer`. Verificar com teste instrumentado Room in-memory: inserir, listar ordenado, rejeitar duplicado, salvar e ler a última taxa

## 5. Tema e componentes base

- [x] 5.1 Criar `ui/theme` com a paleta do original (primary #D4A106, secondary #1A73C7, background #F6F9FC, surfaces de energia/água, header #E8F2FC, error #B3261E), tipografia Inter e cantos arredondados. Verificar com um `@Preview` renderizando cores e tipos
- [x] 5.2 Ler `src/components/MonthPicker.tsx` e implementar o `MonthPicker` (chip com calendário que abre um diálogo com setas de ano, limitado ao ano atual, e grade de 12 meses). Verificar no preview e no emulador que escolher Mar/2025 dispara o callback com (2, 2025)
- [x] 5.3 Ler `RatioBar.tsx` e `SplitPreviewCard.tsx` e implementar `RatioBar` ("Kitnet: N% do consumo total") e `SplitPreviewCard` (KITNET | CASA). Verificar com `@Preview` usando o caso A (35%, R$ 73,00 / R$ 127,00)

## 6. Formulário de lançamento (spec `utility-entries`)

- [x] 6.1 Ler `src/components/EntryForm.tsx`, `LaunchFormCard.tsx` e `src/hooks/useSplit.ts`
- [x] 6.2 Implementar `EntryFormViewModel`/estado: valores iniciais (novo com a última taxa e a leitura anterior pré-preenchidas, ou edição com os valores do lançamento), flag de leitura anterior editada pelo usuário, prévia derivada, validação exibida só após tentativa, salvar (insert/update + saveLastFee) e excluir. Verificar com testes JUnit do ViewModel usando repositórios fake: pré-preenchimentos, a leitura anterior não é sobrescrita depois de editada, e salvar grava a última taxa
- [x] 6.3 Implementar o composable `EntryForm` com as seções "Conta da Casa" (consumo total, Valor total, Taxa de Serviço com máscara) e "Kitnet" (leitura anterior/atual), erros, prévia (consumos com a conta, `RatioBar`, `SplitPreviewCard`), botão Salvar e "Excluir lançamento" na edição, tudo dentro de um cartão com cabeçalho do tipo e botão voltar. Verificar no emulador: digitar o caso A mostra R$ 73,00 / R$ 127,00 e salvar com leitura atual < anterior mostra o erro

## 7. Histórico e cartões de mês (spec `monthly-history`)

- [x] 7.1 Ler `src/components/MonthGroup.tsx`, `src/utils/monthActions.ts` e `app/(tabs)/history.tsx`
- [x] 7.2 Implementar no domínio `groupEntriesByMonth`, `monthStatus` e `combinedAmounts`. Verificar com testes JUnit: ordem decrescente, os 4 status e a soma só das contas lançadas
- [x] 7.3 Implementar os composables `MonthCard` e `CurrentMonthBanner` (título do mês em caixa alta + ano, status, linhas energia/água com Kitnet/Casa, totais) e `MonthActionsDialog` (Editar / Compartilhar se elegível / Cancelar, com as mensagens da spec), com clique e clique longo. Verificar com `@Preview` de um mês completo e de um incompleto
- [x] 7.4 Implementar `HistoryScreen` + ViewModel: título "Controle de consumo", banner do mês atual, "MESES ANTERIORES (N)", paginação em lotes de 4 ao chegar no fim da `LazyColumn`, rodapés "Carregando mais meses..."/"Todos os meses carregados." e texto de vazio. Verificar no emulador com cerca de 10 meses de dados (seed de debug, ver 9.1) que a lista carrega em lotes

## 8. Telas Início e Editar mês, e navegação

- [ ] 8.1 Ler `app/(tabs)/index.tsx`, `src/components/CollapsibleLaunchHeader.tsx`, `src/hooks/useCollapsibleHeader.ts`, `HeaderGeometryBackground.tsx` e `app/_layout.tsx`
- [ ] 8.2 Criar `AppNavHost` com as rotas `home`, `history` e `editMonth/{year}/{month}` (o editMonth com top bar "Editar mês"/nome do mês e botão voltar). Verificar no emulador a navegação de ida e volta entre as três telas
- [ ] 8.3 Implementar `HomeScreen` + ViewModel: header com "MonthPicker", cartões Energia/Água (desabilitados com "Já lançado" ou "Já lançado (Mês Ano)", estado "Mês já lançado"), formulário inline ao escolher o tipo com `BackHandler`, header colapsável ao rolar e travado com o formulário aberto, e a lista "HISTÓRICO" (banner atual, mês selecionado destacado, 2 meses recentes, atalho "Ver historico completo +N meses", textos de vazio). Verificar no emulador os cenários da spec `monthly-history` "Resumo na tela inicial" e da spec `utility-entries` "Criar lançamento a partir do mês selecionado"
- [ ] 8.4 Implementar `EditMonthScreen`: cabeçalho "EDITAR LANÇAMENTO" + período, cartões Energia/Água lado a lado com selo "Lançado", formulário de edição ou de novo lançamento para o mês, e excluir. Verificar no emulador os cenários "Excluir" e "Completar mês pela edição"

## 9. Resumo em PDF e compartilhamento (spec `month-summary-sharing`)

- [ ] 9.1 Adicionar um seed de dados só no build debug (por exemplo, uma ação de debug que insere meses de exemplo, inspirada em `kitnetapp/scripts/seed-months.mjs`). Verificar que ele não existe no build release
- [ ] 9.2 Ler `src/utils/monthSummary.ts`, `shareMonthSummary.ts`, `shareMonthSummaryHtml.ts` e abrir `examples/resumo-exemplo.pdf`
- [ ] 9.3 Implementar `MonthSummaryBuilder` (domínio) que usa as partes exatas do rateio (design, decisão 6). Verificar com testes JUnit que proporcional + taxa == subtotal em cada coluna, que os totais do mês estão corretos e que o resultado é nulo quando falta uma conta
- [ ] 9.4 Implementar `MonthSummaryPdfRenderer` com `PdfDocument` A4: cabeçalho (título, competência, emitido em, ref.), seções Energia/Água com cor de destaque, tabelas "Medição e consumo" e "Rateio do valor", e o bloco escuro "Resumo do mês — valores a pagar". Verificar gerando o PDF de um mês do seed e comparando visualmente com `resumo-exemplo.pdf`
- [ ] 9.5 Configurar o `FileProvider` (`res/xml/file_paths.xml`, pasta `cache/shared`) e o `ShareLauncher` (arquivo `resumo-AAAA-MM.pdf` sobrescrito, `ACTION_SEND` application/pdf, chooser "Compartilhar <Mês Ano>", erros em diálogo "Compartilhar"). Ligar à ação "Compartilhar" do `MonthActionsDialog`. Verificar no emulador que o chooser abre e que o PDF abre num leitor

## 10. Verificação integrada

- [ ] 10.1 Rodar `gradlew testDebugUnitTest connectedDebugAndroidTest assembleRelease` e verificar que tudo passa e que o APK release (com R8) abre sem crash
- [ ] 10.2 Fazer um roteiro manual de paridade lado a lado com o app Expo: lançar os mesmos 3 meses (energia + água) nos dois apps e verificar que os valores kitnet/casa por conta e os totais são idênticos (tolerância de R$ 0,01 por conta, ver design.md, decisão 1), e que os PDFs têm o mesmo conteúdo (salvo a correção de arredondamento documentada)

## Workflow follow-up

- Revisar e arquivar a change (`openspec archive native-android-port`) depois que a implementação for validada.
