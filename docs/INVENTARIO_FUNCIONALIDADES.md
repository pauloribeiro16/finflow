# Inventário de funcionalidades (base do redesenho)

> Levantado do código da v2.13.0 a 2026-12-24. Serve de lista de verificação: o novo design só está completo quando cada linha tiver lugar.
> O `REQUISITOS_FUNCIONAIS.md` descreve a app de 2026-11-01 e está desatualizado.

## Transversal
- [ ] Navegação: Início, Movimentos, Novo movimento, Análise, Património; deslizar entre separadores
- [ ] Mês único em todos os separadores (anterior, seguinte, grelha de meses e anos)
- [ ] Modo privacidade (mostrar valores pede desbloqueio quando o bloqueio está ativo)
- [ ] Modo claro, escuro e automático
- [ ] Português e inglês
- [ ] Conta aberta pelo avatar (foto ou iniciais)
- [ ] Ecrã de arranque e ecrã de bloqueio

## Início
- [ ] Gasto do mês, meta, restante, percentagem da meta, variação face ao mês anterior
- [ ] Valor poupado
- [ ] Aviso para ativar a captura de notificações (só sem permissão)
- [ ] Pendentes: contagem e acesso à revisão
- [ ] Património: total, ganho em euros e percentagem, atalho
- [ ] Últimos 5 movimentos, editar, eliminar com confirmação, ver todos

## Pendentes
- [ ] Um de cada vez (x de n), anterior e seguinte
- [ ] Três categorias sugeridas; "Outra…" por grupos e subcategorias, com pesquisa
- [ ] Contexto; viagem sugerida sem ficar escolhida
- [ ] Investimento: escolher o ativo ou decidir depois
- [ ] Confirmar, editar, descartar, confirmar todos
- [ ] Aviso de correspondência com despesa fixa do mês

## Movimentos
- [ ] Pesquisa; período mês, ano, todos
- [ ] Filtros: tipo, categoria, viagem, contexto, valor, meio de pagamento; contagem, etiquetas removíveis, limpar
- [ ] Soma do que está filtrado e peso no recebido
- [ ] Lista por data; editar e eliminar; reembolsos com custo real

## Novo movimento e edição
- [ ] Despesa, receita, transferência; três passos: valor, categoria, detalhes
- [ ] Calculadora com soma e atalhos de valor
- [ ] Categoria, subcategoria, pesquisa, criar categoria
- [ ] Descrição com estabelecimentos recentes e preenchimento automático
- [ ] Data (hoje, ontem, listas, calendário), contexto, meio de pagamento, marca "fixo"
- [ ] Viagem (só despesas), reembolso ligado a uma despesa, ativo de destino em investimentos

## Análise
- [ ] Euros ou percentagem do que recebo; partilhar relatório do mês
- [ ] Mês: gasto, recebido e poupado face ao mês anterior, à média ou ao ano anterior
- [ ] Mês: categorias com peso, variação, subcategorias e movimentos
- [ ] Mês: contextos, 10 maiores estabelecimentos (idas e média), meios de pagamento
- [ ] Mês: fixos, variáveis e poupança; subscrições, custo anual e subidas de preço
- [ ] Mês: calendário de gastos com movimentos do dia
- [ ] Ano: totais, média mensal, 12 meses, abrir um mês, categorias do ano
- [ ] Ano: evolução de uma categoria, taxa de poupança (meta de 20%), comparação entre anos

## Viagens
- [ ] Lista, criar, editar (nome, emoji, datas, orçamento), apagar sem apagar movimentos
- [ ] Escolher gastos à mão: pesquisa, mês, contexto, escolher todos os visíveis
- [ ] Detalhe: total, por dia, orçamento e quanto resta por dia, subcategorias, dia a dia, dia mais caro
- [ ] Antes, durante e depois; tirar um gasto da viagem
- [ ] Comparar viagens; partilhar resumo

## Património
- [ ] Investimentos: total, capital investido, ganho, reforço mensal, distribuição, filtro por tipo
- [ ] Aplicação: criar, editar, apagar, reforçar, atualizar saldo, posição inicial, alavancado
- [ ] Saldo por alocar, com divisão por vários ativos
- [ ] Importar XTB (ficheiro ou texto) com pré-visualização
- [ ] Cotações Yahoo Finance com aviso prévio, desligadas por omissão
- [ ] Metas de poupança: progresso, ritmo, previsão, criar
- [ ] Orçamentos por categoria: total, disponível, média por dia, estado, criar

## Conta
- [ ] Perfil: nome, foto, moeda, dia de início do ciclo, aspeto, idioma
- [ ] Categorias, subcategorias e contextos: criar e eliminar
- [ ] Orçamentos e metas: criar, editar, arquivar, eliminar
- [ ] Backup cifrado `.finflow`, JSON, CSV, restauro por ficheiro ou texto
- [ ] Bloqueio biométrico e tempo de bloqueio
- [ ] Captura de notificações: permissão, ajuda, notificação de teste
- [ ] Atualizações, histórico de versões, dados do sistema, aviso legal, modo demonstração

## Controlos que hoje não fazem nada
- "Filtrar", em Orçamentos: o toque está vazio.
- "Transição automática (rollover)", em Orçamentos: o interruptor muda, mas não é guardado nem altera cálculos.
- Meta do Início: sem orçamentos e sem rendimento, mostra 3.000 € que o utilizador nunca definiu.
