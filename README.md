# Controle de consumo — app nativo Android

App Android nativo (Kotlin + Jetpack Compose) que divide as contas de **energia** e **água** entre uma **kitnet** e a **casa principal**, proporcionalmente ao consumo medido de cada uma. É a reescrita nativa do app Expo/React Native `kitnetapp`, com paridade de comportamento.

- Package: `com.igoroliveiradev.consumo` (convive no aparelho com o app Expo `com.igoroliveiradev.controledeconsumo`)
- Android 9+ (minSdk 28), targetSdk 37
- Somente pt-BR, dados 100% locais (sem conta, sem rede)

## Screenshots

| Início | Lançamento com prévia | Histórico |
|:---:|:---:|:---:|
| <img src="docs/screenshots/inicio.png" width="240" alt="Tela Início"> | <img src="docs/screenshots/lancamento.png" width="240" alt="Formulário de lançamento com prévia do rateio"> | <img src="docs/screenshots/historico.png" width="240" alt="Histórico de meses"> |

| Ações do mês | Editar mês | Resumo em PDF |
|:---:|:---:|:---:|
| <img src="docs/screenshots/acoes-do-mes.png" width="240" alt="Diálogo de ações do mês"> | <img src="docs/screenshots/editar-mes.png" width="240" alt="Editar lançamento de água"> | <img src="docs/screenshots/pdf-resumo.png" width="240" alt="Demonstrativo de rateio em PDF"> |

Capturas do emulador (Pixel 3a, Android 13) com os dados de exemplo do build debug.

## Funcionalidades

- **Lançamento por mês**: para cada conta (energia ou água) informa-se o valor total da fatura, a taxa de serviço, o consumo total do medidor e as leituras anterior/atual do submedidor da kitnet. A taxa e a leitura anterior são pré-preenchidas a partir do último lançamento.
- **Prévia do rateio em tempo real**: participação da kitnet, barra de proporção e valores kitnet/casa enquanto o formulário é preenchido, com validação dos campos e máscara monetária.
- **Regra de rateio**:
  - valor sem taxa = total − taxa, dividido pela proporção do consumo (kitnet = leitura atual − anterior; casa = total − kitnet);
  - a taxa é dividida 50/50;
  - tudo calculado em centavos inteiros (`Long`): os centavos que sobram vão primeiro para a kitnet e o centavo ímpar da taxa também, de modo que kitnet + casa = valor da fatura, sempre.
- **Tela Início**: seletor de mês, cartões Energia/Água, formulário inline e a lista do histórico com header que recolhe ao rolar.
- **Histórico**: meses agrupados (Completo / Falta energia / Falta água), totais por mês e paginação.
- **Editar mês**: editar ou excluir os lançamentos de um mês, ou completar um mês que só tem uma conta.
- **Compartilhar resumo em PDF**: gera um "Demonstrativo de Rateio" A4 (medições, consumo, rateio por conta e resumo do mês) e abre o seletor de compartilhamento do Android.

## Stack e ferramentas

| Área | Ferramenta / versão |
|---|---|
| Linguagem | Kotlin 2.3 (Kotlin embutido no AGP 9), Java 17 |
| Build | Gradle 9.6, Android Gradle Plugin 9.5.3, version catalog (`gradle/libs.versions.toml`) |
| UI | Jetpack Compose (BOM 2026.09.00), Material 3, Material Icons Extended |
| Navegação | Navigation Compose 2.10 (`home`, `history`, `editMonth/{year}/{month}`) |
| Estado | ViewModel + `StateFlow` (Lifecycle 2.11), Kotlin Coroutines 1.11 |
| Persistência | Room 2.8 com KSP 2.3 (schema exportado em `app/schemas`) |
| PDF | `android.graphics.pdf.PdfDocument` + `Canvas`, compartilhado via `FileProvider` e `ACTION_SEND` |
| Tipografia | Inter (Google Fonts, licença OFL — `third_party/inter/OFL.txt`) |
| Release | R8 (bloco `optimization` do AGP 9) |
| Testes | JUnit 4, kotlinx-coroutines-test, AndroidX Test, Compose UI Test |
| Especificação | [OpenSpec](https://github.com/Fission-AI/OpenSpec) (`openspec/`) |

## Arquitetura

Um único módulo `:app`, em camadas simples:

```
UI (Compose)  →  ViewModel (StateFlow)  →  Repository (Flow)  →  Room
```

- **Injeção de dependência manual** por um `AppContainer` criado em `ConsumoApplication`. Não usa Hilt/Koin.
- **Domínio em Kotlin puro**, sem dependência de Android e coberto por testes JUnit locais.
- Meses usam índice 0–11 internamente, como no app original.

```
app/src/main/java/com/igoroliveiradev/consumo/
├── domain/
│   ├── model/        # UtilityType, Entry, SplitResult, AppSettings
│   ├── split/        # Money (centavos) e SplitCalculator
│   ├── validation/   # EntryValidator
│   ├── format/       # moeda/consumo pt-BR, parsing e máscara monetária
│   ├── period/       # mês atual/anterior, busca de lançamentos por período
│   ├── history/      # agrupamento por mês, status e paginação
│   └── summary/      # MonthSummaryBuilder (dados do PDF)
├── AppContainer.kt   # DI manual (criado em ConsumoApplication)
├── data/             # Room (entities, DAOs, AppDatabase) e repositórios
├── share/            # MonthSummaryPdfRenderer, ShareLauncher, MonthShare
└── ui/
    ├── theme/        # cores, tipografia Inter
    ├── components/   # MonthPicker, RatioBar, SplitPreviewCard, MonthCard, diálogos
    ├── entry/        # formulário de lançamento
    ├── home/         # tela Início
    ├── history/      # tela Histórico
    ├── editmonth/    # tela Editar mês
    └── navigation/   # AppNavHost e rotas
```

Banco: tabelas `entries` (índice único `type, month, year`) e `settings` (chave/valor com a última taxa usada por tipo).

## Como rodar

Requisitos: Android Studio recente (o JBR dele serve como JDK 17+) e Android SDK 37.

```bash
./gradlew assembleDebug                 # APK debug
./gradlew installDebug                  # instala no aparelho/emulador conectado
./gradlew assembleRelease               # APK release com R8
```

No Windows, sem `JAVA_HOME` configurado, use o JBR do Android Studio:

```bash
export JAVA_HOME="/c/Program Files/Android/Android Studio/jbr"
```

### Testes

```bash
./gradlew testDebugUnitTest             # testes unitários (domínio, ViewModels)
./gradlew connectedDebugAndroidTest     # Room, Compose UI e PDF (precisa de emulador/aparelho)
```

`connectedDebugAndroidTest` reinstala o app debug e apaga os dados dele.

### Dados de exemplo (só no build debug)

O build debug inclui um `BroadcastReceiver` que popula o banco com meses de exemplo:

```bash
adb shell am broadcast -f 32 \
  -a com.igoroliveiradev.consumo.debug.SEED \
  -n com.igoroliveiradev.consumo/.debug.DebugSeedReceiver \
  [--ei months 10]
```

## Especificação (OpenSpec)

A reescrita foi planejada e acompanhada com OpenSpec, na change `openspec/changes/native-android-port/`:

- `proposal.md` — motivação e escopo
- `specs/` — requisitos de comportamento: `bill-split`, `utility-entries`, `monthly-history`, `month-summary-sharing`
- `design.md` — decisões técnicas, com o mapa arquivo original → arquivo nativo
- `tasks.md` — checklist de implementação

### Diferenças conscientes em relação ao app Expo

- **Centavos**: o Dinero.js do original dá a sobra ao maior peso e, com consumos decimais, pode gerar fração de centavo. Aqui os valores são sempre centavos exatos e somam a fatura. Em casos raros há diferença de R$ 0,01 por conta.
- **PDF**: as linhas "Valor proporcional" e "Taxa ÷ 2" usam as partes exatas do rateio, então sempre somam o subtotal. No original podiam diferir em 1 centavo.
- **Header da tela Início**: recolhe ao rolar, mas não reproduz exatamente a animação do original.
- **Rotas mortas não portadas**: `new.tsx` e `edit/[id].tsx` do original não eram acessíveis.
- **Sem migração de dados** do app Expo: os dois apps coexistem.

## Licenças de terceiros

- Fonte Inter — SIL Open Font License 1.1 (`third_party/inter/OFL.txt`)
