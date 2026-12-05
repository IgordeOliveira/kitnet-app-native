# Spec Delta

## Purpose

Mostra os lançamentos agrupados por mês, com status de completude e os totais que a kitnet e a casa devem pagar, para que o usuário acompanhe o histórico e chegue rápido a um mês para editar ou compartilhar.

## ADDED Requirements

### Requirement: Agrupamento por mês
O sistema SHALL agrupar os lançamentos por mês/ano (no máximo uma energia e uma água por grupo) e listar os grupos do mais recente para o mais antigo.

#### Scenario: Ordem decrescente
- **WHEN** existem lançamentos de Janeiro 2026, Março 2026 e Dezembro 2025
- **THEN** a lista mostra Março 2026, Janeiro 2026, Dezembro 2025 nessa ordem

### Requirement: Status do mês
Cada mês SHALL exibir um status: "Completo" quando tem energia e água, "Falta agua" quando só tem energia, "Falta energia" quando só tem água, e "Sem lancamentos" quando não tem nenhum.

#### Scenario: Só energia
- **WHEN** um mês tem apenas o lançamento de energia
- **THEN** o status exibido é "Falta agua"

### Requirement: Valores por conta e totais do mês
Cada mês SHALL exibir, para cada conta lançada, os valores a cobrar da kitnet e da casa, e os totais do mês (soma de energia e água) para kitnet e casa. Contas não lançadas SHALL aparecer sem valor; os totais SHALL somar apenas as contas lançadas.

#### Scenario: Totais combinados
- **WHEN** energia cobra kitnet R$ 73,00 / casa R$ 127,00 e água cobra kitnet R$ 40,00 / casa R$ 60,00
- **THEN** o mês mostra total kitnet R$ 113,00 e total casa R$ 187,00

### Requirement: Mês atual em destaque
O sistema SHALL sempre exibir um banner do mês corrente (pela data do aparelho), mesmo sem lançamentos, separado dos meses anteriores.

#### Scenario: Mês atual vazio
- **WHEN** não há lançamentos no mês corrente
- **THEN** o banner do mês corrente aparece com status "Sem lancamentos"

### Requirement: Resumo na tela inicial
A tela inicial SHALL mostrar o banner do mês atual, o mês selecionado para lançamento (se não for o atual e tiver lançamentos, destacado) e os 2 meses anteriores mais recentes. Se houver mais meses, SHALL exibir o atalho "Ver historico completo" com a quantidade restante ("+N meses").

#### Scenario: Atalho para histórico
- **WHEN** existem 5 meses anteriores com lançamentos e o mês selecionado é o atual
- **THEN** a tela inicial mostra 2 deles e o atalho com "+3 meses"

#### Scenario: Sem lançamentos
- **WHEN** não existe nenhum lançamento
- **THEN** a tela inicial exibe "Nenhum registro ainda. Selecione acima para começar."

### Requirement: Histórico completo paginado
A tela de histórico SHALL listar o mês atual e, sob "MESES ANTERIORES (N)", os meses anteriores carregados em lotes de 4 conforme o usuário rola até o fim, exibindo "Carregando mais meses..." durante a carga e "Todos os meses carregados." ao final.

#### Scenario: Rolagem carrega mais
- **WHEN** existem 10 meses anteriores e o usuário rola até o fim da lista com 4 visíveis
- **THEN** mais 4 meses são exibidos

### Requirement: Ações de um mês
Tocar num mês SHALL abrir a tela "Editar mês" daquele período. Toque longo SHALL abrir um diálogo com o nome do mês e as ações "Editar", "Compartilhar" (apenas se o mês estiver completo e válido) e "Cancelar"; sem compartilhar, a mensagem SHALL ser "Complete energia e água para compartilhar o resumo.".

#### Scenario: Toque longo em mês incompleto
- **WHEN** o usuário pressiona longamente um mês que só tem energia
- **THEN** o diálogo mostra apenas "Editar" e "Cancelar" com a mensagem para completar energia e água

#### Scenario: Toque simples
- **WHEN** o usuário toca em Março 2026
- **THEN** abre a tela de edição de Março 2026 com os cartões Energia e Água
