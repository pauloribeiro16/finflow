# CONTRACT — Phase 19: Viagens mais completas

> Papéis: **Planeador** (escreve este contrato) → **Executor** (implementa) → **Validador** (verifica, sem implementar).

**Data:** 2026-12-08 · **Esquema:** sem alterações (v9; `transactions.tripId` já existe)

## 1. Scope & Objective
- Objetivo: a página de uma viagem deve responder a "onde gastei, quando e se está dentro do previsto", e deve ser possível comparar viagens de forma justa.
- Detalhe da viagem:
  - repartição por **subcategoria (folha)**, não só pela categoria-mãe — usa as subcategorias do utilizador tal como existem (sem agrupar por nomes);
  - antes / durante / depois, com o gasto por dia calculado **só com o "durante"**;
  - dia mais caro;
  - dias tocáveis: tocar num dia mostra os movimentos desse dia;
  - lista de movimentos agrupada por dia, com o total de cada dia e a fase (antes / durante / depois);
  - orçamento: se a viagem está a decorrer, quanto se pode gastar por dia até ao fim.
- Comparação entre viagens: gasto por dia (durante) e a maior subcategoria de cada uma.
- Partilhar: um resumo em texto (respeita o modo privacidade — montantes mascarados).
- Registar / editar movimento: escolher a viagem no passo 3; quando a data cai dentro das datas de uma viagem, essa viagem aparece **sugerida, sem ficar escolhida**.
- Corrige: editar um movimento que está numa viagem tirava-o da viagem (`tripId` perdido ao gravar).
- Fora de âmbito: pendentes e filtros de movimentos (fase 20), formas/ícones em toda a app (fase 21).

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T3):** `TripSummary.byLeafCategory` soma o total da viagem; cada entrada é a categoria do movimento (subcategoria ou mãe sem filhos usada diretamente).
- **MUST-2 (T3):** `TripSummary.duringPerDayCents` = durante ÷ dias (null sem datas); `topDay` é o dia com maior gasto (empate → o mais cedo).
- **MUST-3 (T3):** `dayGroups` agrupa os movimentos por dia, com total e fase `BEFORE` / `DURING` / `AFTER` (`DURING` quando não há datas).
- **MUST-4 (T3):** `dailyBudgetLeftCents(today)` só existe com orçamento e datas, e com `today` dentro da viagem: (orçamento − gasto) ÷ dias que faltam (incluindo hoje).
- **MUST-5 (T3):** `suggestTripsForDay(day, trips)` devolve só viagens não arquivadas cujas datas contêm o dia; nunca escolhe uma automaticamente.
- **MUST-6 (T3):** editar e gravar um movimento mantém o `tripId`; escolher outra viagem (ou nenhuma) grava essa escolha.
- **MUST-7 (T3):** o texto partilhado usa `MoneyCents.formatCents(..., isPrivacy)`; com privacidade ligada não contém montantes.

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1 Dados para fora:** a partilha só acontece quando o utilizador toca em "Partilhar" e escolhe a app no seletor do Android (`ACTION_SEND`); nada é enviado automaticamente. Com modo privacidade, os montantes vão mascarados.
- **SEC-2 Entrada não confiável:** não se aplica.
- **SEC-3 Esquema:** não se aplica (sem alterações).
- **SEC-4 Modo privacidade:** todos os montantes novos via `MoneyCents`.
- **SEC-5 Segredos e IDs:** o texto partilhado não inclui IDs internos.
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

### SHOULD Criteria
- **SHOULD-1:** a comparação mostra o gasto por dia só para viagens com datas.
- **SHOULD-2:** o seletor de viagem no registo só aparece em despesas.

## 3. Validation Commands

```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.domain.TripSummaryCalculatorTest"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.screens.addsheet.*"
./gradlew :app:testProdDebugUnitTest
./gradlew :app:lintProdDebug
./gradlew :app:assembleProdDebugAndroidTest
python3 .github/scripts/check_domain_coverage.py
```
