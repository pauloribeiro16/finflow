# CONTRACT — Phase 22: Redesenho "Blocos"

> Aprovado pelo utilizador a 2026-12-24 (quadro "Finflow novo design", página "Blocos, todos os ecrãs").

**Data:** 2026-12-24 · **Esquema:** sem alterações (v9)

## 1. Scope & Objective
- Objetivo: refazer a interface de toda a app na direção "Blocos", com as mesmas funcionalidades (`docs/INVENTARIO_FUNCIONALIDADES.md`). ViewModels, cálculos, base de dados e segurança mantêm-se.
- Cada categoria-mãe tem uma cor fixa em toda a app; a área dos blocos do Início é proporcional ao gasto.
- Letra Rubik incluída na app (`res/font/rubik.ttf`, licença OFL em `docs/OFL-Rubik.txt`).
- Saem: "Filtrar" e "Transição automática" dos Orçamentos (não faziam nada) e a meta inventada de 3.000 € no Início.
- O botão claro/escuro sai do topo e fica na Conta.
- Pedido a 2026-12-24: logótipo novo (à escolha do utilizador) e novo modo de pôr gastos nas viagens ("Fazer a mala", `TripExpensePicker`). Os separadores por data só filtram a lista; nada é escolhido sozinho.
- Pedido a 2026-12-24: 4 designs selecionáveis (`AppDesign`: BLOCKS, CLASSIC, STATEMENT, LEVEL), cada um com o seu logótipo. As funcionalidades são comuns; só o desenho muda.
- Fora de âmbito: novas funcionalidades, commit e publicação.

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T3):** `TreemapLayout` devolve retângulos dentro da área, sem sobreposição, com área proporcional ao valor; ignora valores ≤ 0; junta os que excedem o máximo num bloco "resto" cujo valor é a soma deles.
- **MUST-2 (T3):** a meta do Início é a soma dos orçamentos, senão o recebido, senão não existe (nunca um valor inventado).
- **MUST-3 (T3):** os testes existentes continuam verdes.
- **MUST-4 (T2):** nenhum texto branco fixo sobre cores do tema; modo claro e escuro usam as mesmas funções de cor.
- **MUST-6 (T3):** `DesignContrastTest` mede contraste ≥ 4,5 nos textos dos 4 designs, claro e escuro; `LauncherIconSwitcherTest` confirma um ícone por design.
- **MUST-5:** cada linha do inventário continua acessível.

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1, SEC-2, SEC-3, SEC-5:** não se aplica (só interface).
- **SEC-4 Modo privacidade:** todos os montantes via `MoneyCents` (incluindo os arredondados dos blocos).
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

## 3. Validation Commands

```bash
./gradlew :app:testProdDebugUnitTest --rerun
./gradlew :app:lintProdDebug
./gradlew :app:assembleProdDebugAndroidTest
./gradlew :app:createProdDebugUnitTestCoverageReport && python3 .github/scripts/check_domain_coverage.py
```
