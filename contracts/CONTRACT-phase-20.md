# CONTRACT — Phase 20: Pendentes um a um e Movimentos com filtros simples

> Papéis: **Planeador** (escreve este contrato) → **Executor** (implementa) → **Validador** (verifica, sem implementar).

**Data:** 2026-12-09 · **Esquema:** sem alterações (v9)

## 1. Scope & Objective
- **Pendentes:** a fila mostra um movimento de cada vez (com "x de n", anterior / seguinte).
  - Em vez da lista completa de categorias, 3 sugestões: a categoria já sugerida, as que usaste antes com o mesmo comerciante e as que mais usas desse tipo.
  - "Outra…" abre primeiro os grupos (categorias-mãe) e depois as subcategorias do grupo escolhido (com pesquisa).
  - Se a data cair numa viagem, a viagem aparece sugerida — nunca escolhida automaticamente.
  - "Confirmar todos" mantém-se e não atribui viagens.
- **Movimentos:** pesquisa, período (Mês / Ano / Tudo) e um botão "Filtros" que abre uma folha com tipo, contexto, meio de pagamento, valor, categoria e viagem. Os filtros ativos aparecem como etiquetas que se tiram com um toque; "Limpar" tira todos.
- Fora de âmbito: formas/ícones em toda a app (fase 21).

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T3):** `PendingCategorySuggester.suggest` devolve no máximo 3 categorias distintas, existentes e do tipo do pendente, pela ordem: sugerida → usadas com o mesmo comerciante (mais vezes, depois mais recente) → mais usadas desse tipo.
- **MUST-2 (T3):** confirmar um pendente com viagem escolhida grava o `tripId`; sem escolha grava `null`; "Confirmar todos" grava sempre `null`.
- **MUST-3 (T3):** filtro de categoria apanha a categoria-mãe e as suas subcategorias; filtro de viagem apanha só movimentos dessa viagem.
- **MUST-4 (T3):** `activeFilterCount` conta os filtros ativos (fora período e pesquisa); `clearFilters()` repõe todos sem mexer no período nem na pesquisa.
- **MUST-5 (T3):** os testes existentes de `TransactionsViewModel` e `HomeViewModel` continuam verdes.

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1 Dados para fora:** não se aplica.
- **SEC-2 Entrada não confiável:** os pendentes vêm de notificações; nada novo é lido delas (só se usa comerciante e data já validados).
- **SEC-3 Esquema:** não se aplica.
- **SEC-4 Modo privacidade:** montantes novos via `MoneyCents` (mascarados).
- **SEC-5 Segredos e IDs:** não se aplica.
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

### SHOULD Criteria
- **SHOULD-1:** depois de confirmar ou descartar, a fila passa ao movimento seguinte sem fechar.
- **SHOULD-2:** o botão "Filtros" mostra quantos filtros estão ativos.

## 3. Validation Commands

```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.domain.PendingCategorySuggesterTest"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.screens.transactions.*"
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.screens.home.*"
./gradlew :app:testProdDebugUnitTest
./gradlew :app:lintProdDebug
./gradlew :app:assembleProdDebugAndroidTest
python3 .github/scripts/check_domain_coverage.py
```
