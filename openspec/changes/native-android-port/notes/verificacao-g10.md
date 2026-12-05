# Verificação integrada (grupo 10)

Data: 05/12/2026. Emulador `Pixel_3a_API_33_x86_64` (Android 13).

## 10.1 Testes e release com R8

- `gradlew testDebugUnitTest connectedDebugAndroidTest assembleRelease`: BUILD SUCCESSFUL.
  126 testes unitários e 47 instrumentados, sem falhas.
- **Bug encontrado e corrigido:** o APK release quebrava ao abrir:
  `IllegalAccessError: Class kotlin.collections.f extended by class aj is inaccessible`,
  em `androidx.startup.InitializationProvider` → `ProcessLifecycleInitializer`.
  A causa era `optimization { packageScope = setOf("androidx.**", "kotlin.**", "kotlinx.**") }`,
  vindo do template do AGP 9.5. Com esse escopo, o R8 reempacotou
  `kotlin.collections.CollectionsKt__IteratorsKt` para o pacote raiz (`aj`), mas deixou a
  superclasse package-private `CollectionsKt__IterablesKt` em `kotlin.collections`.
  A correção foi remover `packageScope` e voltar ao escopo padrão (`**`), em
  `app/build.gradle.kts`. Não foi preciso adicionar regras de ProGuard. O APK caiu de 4,3 MB
  para 3,7 MB.
- **Assinatura:** o build release não tem `signingConfig` e gera `app-release-unsigned.apk`.
  Para instalar no emulador, uma cópia foi alinhada (`zipalign`) e assinada com
  `~/.android/debug.keystore` (`apksigner`) fora do projeto. A configuração de build e o
  artefato que vai para distribuição não mudaram. A assinatura de distribuição continua
  pendente.
- No release instalado (`pkgFlags` sem `DEBUGGABLE`), funcionaram sem crash: Início,
  seletor de mês, lançar energia e água (incluindo os pré-preenchimentos de taxa e leitura
  anterior), "Mês já lançado", Editar mês (abrir lançamento e "Excluir lançamento"), atalho
  "Ver historico completo" → tela de histórico ("MESES ANTERIORES (4)"), clique longo →
  Compartilhar → chooser com `resumo-2026-10.pdf` → Print/Save as PDF.
- `adb logcat` filtrado pelo processo do app em nível W ou maior: nenhum erro (nada de
  ClassNotFound, Room ou Compose). Apareceram só avisos do sistema
  (`OnBackInvokedCallback`, `Parcel`).
- O manifesto do release não tem `DebugSeedReceiver`.

## 10.2 Paridade com o app Expo

Os dois apps começaram sem dados (`pm clear`). O Expo, um dev build, rodou com Metro local
(`npx expo start --dev-client --offline`). Os mesmos dados foram digitados à mão nos dois.
O nativo usado foi o APK release.

| Mês | Conta | Fatura | Taxa | Consumo total | Kitnet (leituras) | % kitnet |
|---|---|---|---|---|---|---|
| Set/2026 | Energia | 287,43 | 15,37 | 363,9 kWh | 1000 → 1042,5 (42,5) | 12% |
| Set/2026 | Água | 99,61 | 33,33 | 18 m³ | 100 → 104 (4) | 22% |
| Out/2026 | Energia | 351,19 | 59,95 | 410,7 kWh | 1042,5 → 1330,8 (288,3) | 70% |
| Out/2026 | Água | 142,07 | 41,09 | 21,5 m³ | 104 → 119,3 (15,3) | 71% |
| Nov/2026 | Energia | 312,55 | 12,31 | 395 kWh | 1330,8 → 1352 (21,2) | 5% |
| Nov/2026 | Água | 88,89 | 37,77 | 17,3 m³ | 119,3 → 123,1 (3,8) | 22% |

Os dados cobrem: todas as taxas com centavo ímpar, consumos decimais (363,9 e leituras que
geram ruído de ponto flutuante, como 288.29999999999995), proporções pequenas (5% e 12%) e
grandes (70% e 71%).

| Mês | Conta | Expo kitnet | Expo casa | Nativo kitnet | Nativo casa | Δ kitnet | Δ casa |
|---|---|---|---|---|---|---|---|
| Set | Energia | 39,46 | 247,97 | 39,47 | 247,96 | +0,01 | −0,01 |
| Set | Água | 31,39 | 68,22 | 31,40 | 68,21 | +0,01 | −0,01 |
| Set | **Total** | 70,85 | 316,19 | 70,87 | 316,17 | +0,02 | −0,02 |
| Out | Energia | 234,42 | 116,77 | 234,43 | 116,76 | +0,01 | −0,01 |
| Out | Água | 92,41 | 49,66 | 92,42 | 49,65 | +0,01 | −0,01 |
| Out | **Total** | 326,83 | 166,43 | 326,85 | 166,41 | +0,02 | −0,02 |
| Nov | Energia | 22,27 | 290,28 | 22,28 | 290,27 | +0,01 | −0,01 |
| Nov | Água | 30,12 | 58,77 | 30,12 | 58,77 | 0 | 0 |
| Nov | **Total** | 52,39 | 349,05 | 52,40 | 349,04 | +0,01 | −0,01 |

- Por conta, a diferença é sempre ≤ R$ 0,01, dentro da tolerância da decisão 1. Os totais do
  mês somam as diferenças das duas contas (até R$ 0,02). Em todas as contas,
  kitnet + casa == fatura nos dois apps.
- A causa é a regra de sobra de centavos. O Dinero dá o centavo que sobra ao maior peso e,
  com pesos decimais, devolve frações de centavo que o `formatCurrency` arredonda. O nativo
  arredonda as partes para baixo e dá a sobra primeiro à kitnet. Todos os valores do Expo
  coincidem com uma reprodução feita em Node usando o `dinero.js` do próprio kitnetapp.
- As prévias do formulário mostram os mesmos textos nos dois apps, inclusive a peculiaridade
  do original: "Casa: 122,4 kWh (410,7 − 288.29999999999995)". O número cru aparece nos dois
  apps, porque o `EntryForm.tsx` interpola `split.kitnetConsumption` sem formatar.

### PDF (Outubro 2026)

Arquivos comparados: `resumo-2026-10.pdf`, tirado do cache do Expo via `run-as`, e o PDF
gerado pelo release nativo (lido do cache depois de instalar o debug por cima com a mesma
chave; o texto é idêntico ao do PDF salvo via Print → Save as PDF).

- Cabeçalho, competência, "Emitido em 05 de dezembro de 2026", "Ref. 10/2026", medições
  (410,7 kWh, "1.042,5 → 1.330,8 kWh", 288,3, 122,4, 70%/71%) e textos das tabelas: iguais.
- "Rateio do valor": as diferenças são as esperadas pela **decisão 6**. No Expo,
  energia mostra proporcional 204,44/86,80 e taxa 29,98/29,98, e a coluna casa não soma o
  subtotal (86,80 + 29,98 = 116,78 ≠ 116,77). No nativo, mostra 204,45/86,79 e taxa
  29,98/29,97, e cada coluna soma o subtotal. O mesmo vale para água (20,55/20,55 → 20,55/20,54).
- Subtotais e "Resumo do mês" diferem só pelos R$ 0,01 por conta da tabela acima.
- **Divergência de texto, não corrigida e pendente de decisão:** o nativo tem o subtítulo
  "Detalhamento do rateio de energia e água entre kitnet e casa principal, com base no
  consumo medido e no valor das contas." e o rodapé "Valores calculados por participação no
  consumo, com taxa de serviço dividida igualmente.". Os dois textos estão em
  `kitnetapp/examples/resumo-exemplo.pdf`, que serviu de referência na 9.4, mas não estão no
  template atual `shareMonthSummaryHtml.ts`.
- Detalhe de extração: no PDF nativo, o ")" de "(÷ 2)" usa um glifo alternativo contextual
  da Inter. Visualmente está correto, mas ao copiar ou buscar no PDF esse caractere sai
  como U+E082.
