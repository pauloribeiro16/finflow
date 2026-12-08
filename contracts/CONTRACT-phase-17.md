# CONTRACT — Phase 17: Viagens (gastos por viagem, ao longo de vários meses)

> Papéis: **Planeador** (escreve este contrato) → **Executor** (implementa) → **Validador** (verifica, sem implementar).

**Data:** 2026-12-08 · **Esquema:** v8 → v9 (aprovado pelo utilizador)

## 1. Scope & Objective
- Objetivo: agrupar movimentos de vários meses numa **viagem** e ver, num separador "Viagens" em Análise, quanto se gastou, onde, por dia, antes vs. durante, e comparar viagens.
- Regra do utilizador: **nada é atribuído automaticamente** — os gastos de cada viagem são escolhidos à mão (seletor com pesquisa e filtros). Não há sugestões por datas nem por contexto.
- Fora de âmbito: dividir contas, multi-moeda, escolher viagem no ecrã de novo movimento.
- Ficheiros previstos:
  - `data/entity/TripEntity.kt`, `data/db/TripDao.kt`, `TransactionEntity.tripId`, `TransactionDao` (atribuir/retirar), `AppDatabase` (v9 + `MIGRATION_8_9`), `app/schemas/.../9.json`
  - `BackupSerializer`/`BackupSanitizer`/`AccountViewModel`/`AppContainer`: viagens e `tripId` no backup; restauro liga `tripId` a movimentos já existentes iguais
  - `domain/model/TripModels.kt`, `domain/usecase/TripSummaryCalculator.kt`
  - `ui/screens/trips/` (lista, detalhe, editor, seletor), lente `VIAGENS` em Análise

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T3):** `TripSummaryCalculator` soma só despesas da viagem, líquidas de reembolsos ligados; transferências e receitas não contam.
- **MUST-2 (T3):** divisão por categoria-mãe e subcategoria com percentagens que somam ~100%; ordem decrescente.
- **MUST-3 (T3):** com datas, calcula dias (inclusivo), média por dia, gasto antes do início vs. durante, série diária; sem datas, não inventa dias.
- **MUST-4 (T3):** orçamento opcional: gasto/limite e restante; sem orçamento → nulo.
- **MUST-5 (T3):** comparação entre viagens ordenada por total; viagem sem gastos dá total 0.
- **MUST-6 (T3):** backup exporta `trips` e `tripId`; importar sem esses campos (backups antigos) continua a funcionar; restauro preenche `tripId` em movimentos duplicados que ainda não têm viagem, sem criar duplicados.
- **MUST-7 (T3):** apagar uma viagem retira a ligação dos movimentos (não apaga movimentos).

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1 Dados para fora:** não se aplica (tudo local).
- **SEC-2 Entrada não confiável:** `BackupSanitizer` valida viagens (id, nome ≤ 200, datas no intervalo, início ≤ fim, orçamento ≥ 0 e finito) e `tripId` (id válido e existente no backup ou na BD).
- **SEC-3 Esquema:** v8→v9 (`trips` + `transactions.tripId` + índice), `MIGRATION_8_9`, `9.json` commitado, `RoomMigrationSchemaTest` verde.
- **SEC-4 Modo privacidade:** montantes via `MoneyCents.formatCents`; campo de orçamento via `formatForInput`.
- **SEC-5 Segredos e IDs:** nada sensível registado; ids de viagem são UUID locais.
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

### SHOULD Criteria
- **SHOULD-1:** seletor permite filtrar por mês, contexto e texto, e "selecionar todos os visíveis".
- **SHOULD-2:** um movimento pertence no máximo a uma viagem; o seletor indica quando já está noutra.

## 3. Validation Commands

```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.domain.TripSummaryCalculatorTest"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.data.db.RoomMigrationSchemaTest"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.data.*"
./gradlew :app:createProdDebugUnitTestCoverageReport && python3 .github/scripts/check_domain_coverage.py
./gradlew :app:lintProdDebug
```
