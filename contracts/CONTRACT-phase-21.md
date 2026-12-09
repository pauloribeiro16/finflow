# CONTRACT — Phase 21: Design sóbrio em toda a app

> Papéis: **Planeador** (escreve este contrato) → **Executor** (implementa) → **Validador** (verifica, sem implementar).

**Data:** 2026-12-09 · **Esquema:** sem alterações (v9)

## 1. Scope & Objective
- Direção 2 "cartões sóbrios", aplicada a toda a app:
  - **Formas:** cartões, folhas e painéis com raio 12; controlos (botões, campos, etiquetas, chips) com raio 8; barras de progresso e pontos mantêm-se. Definido num só sítio (`FinflowShapes` + `MaterialTheme.shapes`).
  - **Ícones:** os emojis decorativos da interface passam a ícones de linha (Material Outlined). Os emojis que o utilizador escolhe para as suas viagens ficam (são dados dele).
  - **Texto:** maiúscula só no início da frase ("Confirmar todos", não "Confirmar Todos" nem "CONFIRMAR TODOS"). Nomes próprios, siglas e nomes de categorias do utilizador não mudam.
  - **Barra de topo:** um único componente (`FinflowTopBar`) para os separadores, a Conta (com voltar) e as páginas de viagem.
- Fora de âmbito: novas funcionalidades; textos das notificações do sistema.

## 2. Testable Acceptance Criteria

### MUST Criteria
- **MUST-1 (T2):** nenhum `RoundedCornerShape(...)` com raio entre 9 e 30 dp fora de `FinflowShapes` (verificado por grep).
- **MUST-2 (T2):** nenhum emoji em texto de interface, exceto o emoji de cada viagem e os da lista de escolha de emoji da viagem.
- **MUST-3 (T2):** nenhum texto de interface todo em maiúsculas além de siglas (MB WAY, XTB, IGCP, CTT, PPR, ETF).
- **MUST-4 (T3):** os testes existentes continuam verdes (textos testados atualizados apenas na capitalização).

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1..3, SEC-5:** não se aplica (só interface).
- **SEC-4 Modo privacidade:** nenhum montante passa a ser mostrado fora de `MoneyCents`.
- **SEC-6 CI:** testes + lint + gate de cobertura + `assembleProdDebugAndroidTest`.

### SHOULD Criteria
- **SHOULD-1:** na Conta, a barra de topo tem seta de voltar.
- **SHOULD-2:** o separador Viagens não repete o título "Viagens" que já está na barra.

## 3. Validation Commands

```bash
grep -rnoE "RoundedCornerShape\((9|[12][0-9]|30)\.dp\)" app/src/main/kotlin
./gradlew :app:testProdDebugUnitTest
./gradlew :app:lintProdDebug
./gradlew :app:assembleProdDebugAndroidTest
python3 .github/scripts/check_domain_coverage.py
```
