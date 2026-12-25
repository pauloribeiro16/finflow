# CONTRACT — Phase 24: Aberturas e passagens por design

## 1. Scope & Objective
- Objetivo: uma abertura diferente por design e passagens a condizer dentro da app.
- Fora de âmbito: dados, cálculos, bloqueio, dependências novas.

## 2. Testable Acceptance Criteria
- **MUST-1:** cada `AppDesign` tem abertura própria, em claro e escuro, com menos de 1,5 s; um toque salta-a.
- **MUST-2:** trocar de design mostra a abertura do novo.
- **MUST-3:** separadores, meses e Conta têm passagem por design, sem perder a posição de leitura.
- **MUST-4 (T3):** curvas começam em 0 e acabam em 1; os blocos enchem o ecrã sem se sobreporem.
- **MUST-5:** o ecrã de bloqueio continua por baixo da abertura; a app nunca aparece antes de desbloquear.
- **SEC-1 a SEC-5:** não se aplica (só apresentação). **SEC-6:** testes, lint, cobertura e build.

## 3. Validation Commands
```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.ui.motion.*"
```
