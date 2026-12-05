# Spec Delta

## Purpose

Define como o valor de uma fatura de energia ou água é dividido entre a kitnet e a casa principal, com resultado exato ao centavo, para que os valores cobrados sempre somem o valor da fatura.

## ADDED Requirements

### Requirement: Entradas válidas para o rateio
O sistema SHALL calcular o rateio somente quando: consumo total > 0; consumo da kitnet ≥ 0 e ≤ consumo total; taxa de serviço > 0; e valor da fatura > taxa de serviço. Caso contrário o rateio SHALL ser considerado indisponível (sem valores).

#### Scenario: Taxa de serviço zero
- **WHEN** o rateio é solicitado com consumo total 100, consumo kitnet 30, fatura R$ 200,00 e taxa R$ 0,00
- **THEN** nenhum rateio é produzido

#### Scenario: Fatura igual à taxa
- **WHEN** o rateio é solicitado com fatura R$ 59,95 e taxa R$ 59,95
- **THEN** nenhum rateio é produzido

#### Scenario: Kitnet consome mais que o total
- **WHEN** o consumo da kitnet é maior que o consumo total
- **THEN** nenhum rateio é produzido

#### Scenario: Consumo total zero
- **WHEN** o consumo total é 0
- **THEN** nenhum rateio é produzido

### Requirement: Consumo da casa e proporção da kitnet
O sistema SHALL calcular o consumo da casa como consumo total − consumo da kitnet, e a proporção da kitnet como consumo da kitnet ÷ consumo total. Consumos podem ter casas decimais.

#### Scenario: Proporção com valores inteiros
- **WHEN** consumo total é 120 e consumo kitnet é 42
- **THEN** consumo da casa é 78 e a proporção da kitnet é 35%

### Requirement: Taxa de serviço deduzida antes da proporção
O valor da fatura já inclui a taxa de serviço. O sistema SHALL subtrair a taxa do valor da fatura e aplicar a proporção de consumo somente sobre o valor restante (valor de consumo), nunca sobre o valor total.

#### Scenario: Caso A
- **WHEN** consumo total 120, kitnet 42, fatura R$ 200,00, taxa R$ 20,00
- **THEN** valor de consumo é R$ 180,00, parte kitnet R$ 63,00 e parte casa R$ 117,00

#### Scenario: Proporção não aplicada sobre o total
- **WHEN** consumo total 87,5, kitnet 55, fatura R$ 437,90, taxa R$ 59,95
- **THEN** valor de consumo é R$ 377,95 e a parte kitnet difere de proporção × R$ 437,90 em mais de R$ 0,01

### Requirement: Divisão exata ao centavo
O sistema SHALL dividir o valor de consumo entre kitnet e casa na proporção dos consumos, operando em centavos inteiros, de forma que parte kitnet + parte casa + taxa == valor da fatura exatamente. Centavos de sobra da divisão SHALL ser atribuídos primeiro à kitnet.

#### Scenario: Três partes somam a fatura
- **WHEN** consumo total 87,5, kitnet 55, fatura R$ 437,90, taxa R$ 59,95
- **THEN** parte kitnet + parte casa + R$ 59,95 == R$ 437,90 sem diferença de arredondamento

### Requirement: Valores a cobrar
Cada parte SHALL pagar metade da taxa de serviço. O valor a cobrar da kitnet SHALL ser parte kitnet + metade da taxa (com o centavo ímpar da taxa indo para a kitnet), e o valor da casa SHALL ser valor da fatura − valor da kitnet, garantindo kitnet + casa == fatura.

#### Scenario: Caso A — valores a cobrar
- **WHEN** consumo total 120, kitnet 42, fatura R$ 200,00, taxa R$ 20,00
- **THEN** a kitnet paga R$ 73,00 e a casa paga R$ 127,00, somando R$ 200,00

#### Scenario: Taxa com centavo ímpar
- **WHEN** a taxa de serviço é R$ 59,95
- **THEN** a kitnet recebe R$ 29,98 da taxa, a casa R$ 29,97, e kitnet + casa == fatura
