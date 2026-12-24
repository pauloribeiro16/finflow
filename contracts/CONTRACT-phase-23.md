# CONTRACT — Phase 23: Cópia automática diária

## 1. Scope & Objective
- Objetivo: guardar uma cópia cifrada por dia numa pasta escolhida pelo utilizador, para a abrir no dashboard ou restaurar.
- Fora de âmbito: servidor próprio, sincronização em tempo real, pendentes na cópia, mudanças de esquema.
- Ficheiros previstos: `data/backup/*`, `domain/usecase/AutoBackupPolicy.kt`, ecrã de Cópias de segurança.

## 2. Testable Acceptance Criteria
### MUST Criteria
- **MUST-1 (T3):** desligada por omissão; ligar pede palavra-passe aceite pela `BackupPasswordPolicy` e uma pasta.
- **MUST-2 (T3):** no máximo uma cópia automática por dia; "Guardar agora" grava sempre.
- **MUST-3 (T3):** cada cópia é um ficheiro novo, relido e comparado; se falhar, o incompleto é apagado e as anteriores ficam.
- **MUST-4 (T3):** nunca grava com 0 movimentos; mantém 7 cópias e só apaga as que criou.
- **MUST-5 (T3):** a cópia abre com `BackupCrypto.decrypt` e a palavra-passe escolhida.
- **MUST-6:** o Início não mostra o estado vazio antes de carregar.

### MUST — Gate de Segurança & Privacidade (AGENTS.md §6.1)
- **SEC-1 Dados para fora:** opt-in explícito, para a pasta escolhida, sempre cifrado; sem ligações de rede da app; política e cartão atualizados.
- **SEC-2 Entrada não confiável:** o conteúdo relido só é comparado, nunca interpretado.
- **SEC-3 Esquema:** não se aplica.
- **SEC-4 Modo privacidade:** sem montantes novos no ecrã.
- **SEC-5 Segredos e IDs:** palavra-passe cifrada com o Android Keystore, fora das cópias do Android; nada em log.
- **SEC-6 CI:** testes, lint, cobertura e build.

## 3. Validation Commands
```bash
./gradlew :app:testProdDebugUnitTest --tests "com.financas.app.data.backup.*" --tests "com.financas.app.domain.usecase.AutoBackupPolicyTest"
./gradlew :app:lintProdDebug
```
