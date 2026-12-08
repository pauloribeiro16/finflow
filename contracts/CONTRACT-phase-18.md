# CONTRACT — Phase 18: Análise em Mês / Ano / Viagens e Início mais limpo

> Papéis: **Planeador** (escreve este contrato) → **Executor** (implementa) → **Validador** (verifica, sem implementar).

**Data:** 2026-12-08 · **Esquema:** sem alterações (v9)

## 1. Scope & Objective
- Objetivo: acabar com a repetição na Análise. Os 8 separadores (Visão Anual, No Quê, Onde, Como, Evolução, Comparar, Calendário, Viagens) passam a 3, um por pergunta:
  - **Mês** — "como está este mês?": resumo (gasto, recebido, poupado) com a diferença face a uma base escolhida (mês anterior, média, ano anterior) embutida; categorias com donut e uma única lista (variação por categoria, subcategorias e movimentos); secções que se abrem: "Onde e com quê" (contextos, lojas, meios de pagamento), "Fixos e subscrições", "Dia a dia" (calendário).
  - **Ano** — "como evoluo?": junta Visão Anual e Evolução sem repetir: totais do ano, 12 meses, taxa de poupança, evolução de uma categoria, categorias do ano, comparação entre anos.
  - **Viagens** — sem alterações de conteúdo.
- Início: fica só o que é do mês corrente (meta do mês, pendentes, últimos movimentos e uma linha do património). Saem "Média diária", "Maior categoria" e "Ritmo semanal" (passam a viver na Análise → Mês → Dia a dia / categorias).
- Remove botões sem ação ("Exportar PDF", "Novo limite") e o cartão "Insight inteligente".
- Fora de âmbito: viagens mais completas (fase 19), pendentes e filtros de movimentos (fase 20), formas/ícones em toda a app (fase 21).

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T3):** `AnalyticsLens` tem exatamente `MES`, `ANO`, `VIAGENS`; a lente inicial é `MES`.
- **MUST-2 (T3):** `MonthComparisonUi.deltaByCategory` tem uma entrada por categoria-mãe com gasto no mês ou na base (não só as 5 maiores subidas/descidas).
- **MUST-3 (T3):** a evolução de categoria e a taxa de poupança seguem o **ano escolhido** em Ano (não o ano do mês global); mudar o ano não altera os cálculos do mês (a média mensal usada como base continua a ser a do ano do mês).
- **MUST-4 (T3):** os testes existentes de `AnalyticsViewModelTest` continuam verdes (os cálculos não mudam).
- **MUST-5 (T2):** nenhum bloco de informação aparece em dois separadores da Análise.

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1 Dados para fora:** não se aplica.
- **SEC-2 Entrada não confiável:** não se aplica (só interface).
- **SEC-3 Esquema:** não se aplica.
- **SEC-4 Modo privacidade:** todos os montantes novos via `MoneyCents`/`formatValue` (mascarados).
- **SEC-5 Segredos e IDs:** não se aplica.
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

### SHOULD Criteria
- **SHOULD-1:** o topo da Análise mostra o seletor de mês em Mês, o de ano em Ano e nada em Viagens.
- **SHOULD-2:** em Ano, tocar num mês leva à Análise → Mês desse mês.

## 3. Validation Commands

```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.screens.analytics.*"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.screens.home.*"
./gradlew :app:testProdDebugUnitTest
./gradlew :app:lintProdDebug
./gradlew :app:assembleProdDebugAndroidTest
```
