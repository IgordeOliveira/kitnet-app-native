# Spec Delta

## Purpose

Permite registrar, editar e excluir os lançamentos mensais de energia e água (consumo da casa, leituras do medidor da kitnet, valor da fatura e taxa de serviço), mantendo-os salvos no aparelho.

## ADDED Requirements

### Requirement: Dados de um lançamento
Um lançamento SHALL conter: tipo (energia ou água), mês e ano, consumo total da casa, leitura anterior e atual do medidor da kitnet, consumo da kitnet (atual − anterior), valor total da fatura, taxa de serviço e data de criação. Energia usa a unidade kWh e água m³.

#### Scenario: Consumo da kitnet derivado das leituras
- **WHEN** o usuário informa leitura anterior 1200 e leitura atual 1242
- **THEN** o lançamento é salvo com consumo da kitnet 42

### Requirement: Persistência local
Os lançamentos e as configurações SHALL ser salvos no armazenamento local do aparelho e SHALL continuar disponíveis após fechar e reabrir o app, sem conexão de rede.

#### Scenario: Reabrir o app
- **WHEN** o usuário salva um lançamento, fecha o app e o abre novamente
- **THEN** o lançamento aparece com os mesmos valores

### Requirement: Um lançamento por tipo e mês
O sistema SHALL impedir dois lançamentos do mesmo tipo para o mesmo mês/ano, exibindo "Já existe um lançamento deste tipo para este mês.". Ao editar, o próprio lançamento não conta como duplicado.

#### Scenario: Duplicado bloqueado
- **WHEN** já existe energia de Março 2026 e o usuário tenta salvar outra energia de Março 2026
- **THEN** o lançamento não é salvo e a mensagem de duplicado é exibida

#### Scenario: Editar sem mudar período
- **WHEN** o usuário edita a energia de Março 2026 e salva
- **THEN** o lançamento é atualizado sem erro de duplicado

### Requirement: Validação do formulário
Ao tentar salvar, o sistema SHALL validar os campos e exibir todas as mensagens de erro aplicáveis, sem salvar: consumo total ausente ou ≤ 0; leituras ausentes ou negativas; leitura atual < anterior; consumo da kitnet > total; fatura ausente ou ≤ 0; taxa ausente ou ≤ 0; fatura ≤ taxa; rateio impossível.

#### Scenario: Leitura atual menor que a anterior
- **WHEN** leitura anterior é 500, leitura atual é 480 e o usuário toca em Salvar
- **THEN** é exibido "A leitura atual deve ser maior ou igual à leitura anterior." e nada é salvo

#### Scenario: Erros só após tentativa
- **WHEN** o formulário está incompleto e o usuário ainda não tocou em Salvar
- **THEN** nenhuma mensagem de erro é exibida

#### Scenario: Fatura não maior que a taxa
- **WHEN** fatura é R$ 50,00, taxa é R$ 50,00 e o usuário toca em Salvar
- **THEN** é exibido "O valor total da fatura deve ser maior que a taxa de serviço (a taxa já está incluída no total)."

### Requirement: Entrada de valores monetários
Os campos de valor da fatura e taxa SHALL usar máscara de moeda BRL enquanto o usuário digita: apenas dígitos são considerados, interpretados como centavos, exibidos como "R$ 1.234,56"; sem dígitos diferentes de zero o campo fica vazio.

#### Scenario: Digitação com máscara
- **WHEN** o usuário digita "43790" no campo de valor total
- **THEN** o campo exibe "R$ 437,90" e o valor considerado é 437,90

### Requirement: Entrada de consumo e leituras
Os campos de consumo e leituras SHALL aceitar números decimais com ponto ("45.5") ou vírgula ("45,5"); com vírgula, pontos são tratados como separador de milhar.

#### Scenario: Decimal com vírgula
- **WHEN** o usuário digita "1.234,5" no consumo total
- **THEN** o valor considerado é 1234,5

### Requirement: Pré-preenchimento da taxa de serviço
Ao salvar um lançamento, o sistema SHALL lembrar a taxa de serviço usada para aquele tipo. Num novo lançamento, o campo de taxa SHALL vir preenchido com a última taxa salva do mesmo tipo, se houver.

#### Scenario: Nova energia usa última taxa de energia
- **WHEN** a última energia foi salva com taxa R$ 12,30 e o usuário inicia um novo lançamento de energia
- **THEN** o campo de taxa já mostra "R$ 12,30"

### Requirement: Pré-preenchimento da leitura anterior
Num novo lançamento, a leitura anterior da kitnet SHALL vir preenchida com a leitura atual do lançamento do mesmo tipo no mês imediatamente anterior (Janeiro → Dezembro do ano anterior), quando ela existir e for > 0. Depois que o usuário editar o campo, ele não SHALL ser sobrescrito automaticamente.

#### Scenario: Virada de ano
- **WHEN** existe água de Dezembro 2025 com leitura atual 310 e o usuário inicia água de Janeiro 2026
- **THEN** a leitura anterior vem preenchida com 310

#### Scenario: Sem mês anterior
- **WHEN** não existe lançamento do mesmo tipo no mês anterior
- **THEN** a leitura anterior fica vazia

### Requirement: Prévia ao vivo do rateio
Enquanto o usuário preenche o formulário, sempre que os valores permitirem um rateio, o sistema SHALL exibir: consumo da kitnet e da casa com a conta usada, a porcentagem da kitnet sobre o consumo total (barra de proporção) e os valores a cobrar da kitnet e da casa.

#### Scenario: Prévia atualiza ao digitar
- **WHEN** o formulário tem consumo total 120, leituras 0 e 42, fatura R$ 200,00 e taxa R$ 20,00
- **THEN** a prévia mostra "Kitnet: 35% do consumo total", kitnet R$ 73,00 e casa R$ 127,00

### Requirement: Criar lançamento a partir do mês selecionado
O usuário SHALL escolher um mês/ano (anos até o atual) e depois o tipo. Tipos já lançados naquele mês SHALL aparecer desabilitados com indicação "Já lançado"; se energia e água já existirem, o sistema SHALL informar "Mês já lançado". Após salvar, o formulário fecha e volta à escolha de tipo.

#### Scenario: Tipo já lançado
- **WHEN** o mês selecionado já tem energia
- **THEN** o cartão de energia aparece desabilitado com "Já lançado" e só água pode ser escolhida

### Requirement: Editar e excluir lançamento
A partir de um mês do histórico, o usuário SHALL poder abrir energia ou água daquele mês: se existir, o formulário abre preenchido com opção "Excluir lançamento"; se não existir, abre um novo lançamento para aquele mês. Excluir remove o lançamento imediatamente.

#### Scenario: Excluir
- **WHEN** o usuário abre a água de Março 2026 e toca em "Excluir lançamento"
- **THEN** a água de Março 2026 deixa de existir e o mês passa a indicar "Falta agua"

#### Scenario: Completar mês pela edição
- **WHEN** o usuário abre "Editar mês" de um mês sem água e escolhe Água
- **THEN** abre um formulário novo de água para aquele mês
