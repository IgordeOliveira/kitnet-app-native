# Spec Delta

## Purpose

Gera o "Demonstrativo de Rateio" de um mês completo em PDF e permite compartilhá-lo com outros apps, para que o morador da kitnet veja como o valor cobrado foi calculado.

## ADDED Requirements

### Requirement: Mês elegível para compartilhamento
O compartilhamento SHALL estar disponível somente para meses que têm lançamento de energia e de água, ambos com rateio válido. Se o resumo não puder ser gerado, o sistema SHALL exibir "Não foi possível gerar o resumo deste mês.".

#### Scenario: Mês completo
- **WHEN** o mês tem energia e água válidos e o usuário escolhe "Compartilhar"
- **THEN** o PDF é gerado e o seletor de compartilhamento do Android é aberto

### Requirement: Cabeçalho do demonstrativo
O PDF SHALL ser uma página A4 com o título "Demonstrativo de Rateio", "Competência: <Mês Ano>", "Emitido em <dia de mês de ano>" (data atual em pt-BR) e "Ref. MM/AAAA".

#### Scenario: Referência do período
- **WHEN** o demonstrativo de Março 2026 é emitido em 5 de abril de 2026
- **THEN** o cabeçalho mostra "Competência: Março 2026", "Emitido em 05 de abril de 2026" e "Ref. 03/2026"

### Requirement: Seção por conta
Para Energia e depois Água, o PDF SHALL mostrar: valor da conta; bloco "Medição e consumo" (consumo total, leitura kitnet "anterior → atual unidade", consumo kitnet, consumo casa, participação da kitnet em % inteiro); e bloco "Rateio do valor" com colunas Kitnet/Casa para valor proporcional, taxa de serviço (÷ 2) e subtotal.

#### Scenario: Linhas do rateio somam o subtotal
- **WHEN** a seção de energia é gerada para fatura R$ 437,90 e taxa R$ 59,95
- **THEN** em cada coluna, valor proporcional + taxa de serviço == subtotal exibido, e subtotal kitnet + subtotal casa == R$ 437,90

### Requirement: Resumo a pagar
O PDF SHALL terminar com "Resumo do mês — valores a pagar": uma linha por conta (Energia, Água) com os valores da kitnet e da casa e a linha "Total do mês" com as somas.

#### Scenario: Total do mês
- **WHEN** energia cobra kitnet R$ 73,00 / casa R$ 127,00 e água kitnet R$ 40,00 / casa R$ 60,00
- **THEN** a linha "Total do mês" mostra R$ 113,00 e R$ 187,00

### Requirement: Arquivo e compartilhamento
O PDF SHALL ser salvo com o nome "resumo-AAAA-MM.pdf" (substituindo um anterior de mesmo nome) e compartilhado como application/pdf com título "Compartilhar <Mês Ano>". Falhas SHALL ser informadas ao usuário num diálogo "Compartilhar" com a mensagem do erro.

#### Scenario: Nome do arquivo
- **WHEN** o usuário compartilha Março 2026
- **THEN** o arquivo compartilhado se chama "resumo-2026-03.pdf"
