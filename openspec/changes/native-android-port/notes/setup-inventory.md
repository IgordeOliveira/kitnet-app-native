# Inventário do setup (tarefa 1.1)

Levantado de `D:\code\kitnetapp` (`package.json`, `app.json`, `src/theme/index.ts`, `android/app/src/main/res`).

## Identidade
- Nome exibido: **Controle de consumo** (`app.json` → `expo.name`)
- Package original: `com.igoroliveiradev.controledeconsumo` → nativo: `com.igoroliveiradev.consumo`
- Orientação: retrato; tema só claro (`userInterfaceStyle: light`)
- Fundo da janela / header: `#E8F2FC`

## Ícones (trazidos)
- Adaptativo: foreground, background e monochrome (`assets/android-icon-*.png`), copiados nas versões já geradas pelo prebuild (`android/app/src/main/res/mipmap-{m,h,xh,xxh,xxxh}dpi/*.webp`) e `mipmap-anydpi/ic_launcher{,_round}.xml`
- Cor de fundo declarada do ícone: `#E6F4FE` (não usada, pois há imagem de fundo)

## Fonte (trazida)
- Inter 400/500/600/700 (`@expo-google-fonts/inter`, OFL 1.1) → `res/font/inter_*.ttf` + família `@font/inter`; licença em `third_party/inter/OFL.txt`
- Mapeamento de tipografia (MD3 → peso): display/headlineLarge = 700; displaySmall, headlineMedium/Small, titleLarge, labelLarge = 600; titleMedium/Small, labelMedium/Small = 500; body* = 400

## Cores (para `ui/theme`, grupo 5)
| Token | Valor |
|---|---|
| energy / primary | `#D4A106` |
| energySurface | `#FFF8E0` |
| water / secondary | `#1A73C7` |
| waterSurface | `#E3F2FD` |
| HEADER_SURFACE / secondaryContainer | `#E8F2FC` |
| onPrimary | `#1A2B3D` |
| primaryContainer / onPrimaryContainer | `#FFF3C4` / `#5C4A00` |
| onSecondary | `#FFFFFF` |
| onSecondaryContainer, onBackground, onSurface | `#1A2B3D` |
| background | `#F6F9FC` |
| surface | `#FFFFFF` |
| surfaceVariant / onSurfaceVariant | `#E8EEF5` / `#4A5F73` |
| outline / outlineVariant | `#9BB5CE` / `#D0DFED` |
| error | `#B3261E` |
| roundness | 16 dp |

## Não trazidos
- `icon.png`, `favicon.png`, `splash-icon.png` (sem splash screen dedicada no nativo; Expo-only)
