# NOTAS

## 2026-11-09 — auditoria de segurança v2.5.2
O audit de 2026-11-01 ficou desatualizado: a app tem agora INTERNET, auto-updater com REQUEST_INSTALL_PACKAGES e o repo é público.
Principal risco: o backup JSON completo, sem cifra, é gravado em Downloads a cada atualização e anula o SQLCipher. Seguem-se o bypass do bloqueio biométrico via relógio do sistema e a chave de assinatura exposta a uma action não fixada no release.yml.
Fonte: `SECURITY_AUDIT_2026-11-09.md` (14 achados, prioridades no fim).

## 2026-11-09 — correções da auditoria de segurança
Corrigidos S1–S9 e S11–S13; S10 aceite; S14 parcial (SQLCipher 4.17.0, pois ≥4.18 exige compileSdk 36+).
Gotchas: `FLAG_SECURE` torna as capturas de ecrã pretas em release (usar `uiautomator dump`); o certificado de release está fixado em `UpdateSignatureCheck.RELEASE_CERT_SHA256` e no `release.yml` — trocar a chave obriga a atualizar ambos; os testes androidTest já não compilavam antes destas alterações.
Fonte: `SECURITY_AUDIT_2026-11-09.md` (secção "Estado das correções").


## 2026-11-09 — v2.6.0: atualização de plataforma
Gradle 9.9, AGP 9.5 (Kotlin incorporado: sem plugin `kotlin-android`, `kotlin { compilerOptions }` em vez de `kotlinOptions`, `resValues = true` obrigatório para `resValue`), Kotlin 2.4.21, KSP 2.3.13 (KSP1 removido), compileSdk 37 / targetSdk 36, SQLCipher 4.20.0, Room 2.8.5, Compose BOM 2026.09.00.
Gotchas: o lint novo do Compose exige `Locale.ROOT` em pesquisas dentro de composables (NonObservableLocale); o primeiro build depois da atualização demora ~20 min (caches frias, lint ×2, R8 ×2).
Não testado no emulador (falta de RAM): validar a atualização 2.5.2 → 2.6.0 num telemóvel antes de publicar.

## 2026-11-09 — novo movimento em 3 passos e deteção de comerciante
O ecrã de novo movimento passou a 3 passos (Valor → Categoria → Detalhes) para o valor ficar visível junto ao teclado; editar ou rever pendente abre nos Detalhes.
"Comerciante desconhecido" vinha de o serviço só ler título/texto/bigText/subText e de faltarem preposições ("de", "à", "at"); agora lê também linhas agrupadas, mensagens e resumo, ignora referências de cartão e usa "Pagamento <app>"/"Recebimento <app>" como fallback, guardando o texto original no pendente.
Fontes: `AddTransactionBottomSheet.kt`, `BankNotificationParser.kt`, `FinancialNotificationListenerService.kt`.

## 2026-11-10 — modo privacidade (ocultação de montantes com máscara)
Adicionado botão de olho (👁️/👁️‍🗨️) na barra superior do Finflow e interruptor em Conta → Segurança para mascarar instantaneamente todos os valores monetários com "•••• €" (mantendo categorias, datas, percentagens e gráficos operacionais).
Implementado de forma cirúrgica em `MoneyCents.formatCents`/`formatPt` com toggle reativo via `UserProfileStore.privacyModeFlow` e `LocalPrivacyMode`, garantindo recomposição atómica em todos os ecrãs sem expor montantes reais em apresentações a terceiros.
Fontes: `MoneyCents.kt`, `UserProfileStore.kt`, `MainScaffold.kt`, `AccountScreen.kt`, `MoneyCentsTest.kt`.

## 2026-11-11 — cobertura integral do modo privacidade em todos os ecrãs e gráficos
O modo privacidade passou a cobrir 100% dos valores monetários em todos os separadores: todas as lentes de Análise (No Quê, Onde, Como, Evolução, Comparar, Calendário, Subscrições), eixos Y e legendas dos gráficos Canvas, ecrãs de Orçamentos/Metas/Investimentos, cartões de património e badges de movimentos.
O `AnalyticsViewModel` passa a observar ativamente `userProfileStore.privacyModeFlow` e o `UserProfileStore` atualiza `MoneyCents.isPrivacyModeEnabled` antes de emitir no fluxo, assegurando consistência reativa atómica sem valores residuais.
Fontes: `AnalyticsViewModel.kt`, `InteractiveChartsCanvas.kt`, `UserProfileStore.kt`, `BudgetsGoalsScreen.kt`, `AnalyticsScreen.kt`.

## 2026-11-11 — estimativa diária Yahoo Finance, catalogação de posições e sanitização XTB
Adicionado suporte a cotações em tempo real via Yahoo Finance (v8 chart API nativa, zero dependências externas) para ativos com ticker e unidades detidas.
Implementada a catalogação completa das posições iniciais (volume, preço médio de compra, capital investido e selo '⚡ 2x Alavancado' para instrumentos como o Nasdaq LQQ), permitindo comparar a posição de entrada com a cotação estimada atual.
Garantida sanitização rigorosa da extração da XTB: zero IDs de conta, zero IDs de ordens/posições e deduplicação de dividendos/juros via hash anónimo SHA-256. Migração Room 7 -> 8 adiciona colunas `ticker` e `units` sem perda de dados.
Fontes: `YahooFinanceQuoteService.kt`, `PortfolioMarketSyncUseCase.kt`, `XtbTickerMapper.kt`, `XtbSyncEngine.kt`, `BudgetsGoalsScreen.kt`, `InvestmentAssetEntity.kt`.


## 2026-11-11 — auditoria de segurança das alterações v2.6.0 → v2.7.0
Sem achados altos. Principal: a sincronização Yahoo Finance corre sozinha ao abrir Investimentos e envia os tickers da carteira sem opt-in, contradizendo a política de privacidade e o cartão "só GitHub" (N1). Segue-se a integridade dos valores: câmbio fixo 1.10 em caso de falha e GBp/GBP/CHF tratados como EUR (N2).
Gotcha: a chave de deduplicação XTB não inclui o ticker, por isso dividendos iguais no mesmo dia colidem (N4).
Fonte: `SECURITY_AUDIT_2026-11-11.md` (N1–N8 + recomendações gerais).

## 2026-11-11 — correções da auditoria N1–N8
Cotações Yahoo passaram a opt-in (aviso + interruptor em Conta → Versão, desligado por omissão); APIs via `SafeHttp` (allowlist, sem redirects, 512 KB); câmbio por moeda sem fallback fixo e GBp÷100; dedup XTB v2 com instrumento + ocorrência (chaves antigas aceites uma vez cada); backup `.finflow` cifrado (PBKDF2 310k + AES-GCM); pendentes >30 dias apagados; tapjacking (`setHideOverlayWindows`); Dependabot + CodeQL.
Não feito: chave da BD ligada à autenticação (partiria a captura de notificações em segundo plano), testes de migração (exige `room-testing`), `verification-metadata.xml`; secret scanning tem de ser ativado nas definições do GitHub.
Fonte: `SECURITY_AUDIT_2026-11-11.md` (secção "Estado das correções").

## 2026-11-11 — manutenção: migrações, privacidade em formulários, tradução, ecrãs
`RoomMigrationSchemaTest` (JVM + `sqlite-jdbc`) aplica 1→8 e compara com `app/schemas/.../8.json`; o esquema v1–v7 é reconstruído a partir do v8 (o repo começa em v6 e as entidades só mudaram via migrações). Bug: `formatPt()` mascarado era usado para pré-preencher campos → `formatForInput()`. Tradução via `tr(pt, en)` + `AppLocale` global atualizado antes do flow e `key(appLanguage)` no MainScaffold. Ecrãs gigantes divididos por ficheiro (privates → internal).
Gotchas: os testes de UI estavam escritos para uma UI antiga e esperam português (a app arranca em EN); o OnePlus bloqueia toques injetados perto da barra de estado. Não correr testes no telemóvel do utilizador (altera dados).

## 2026-11-11 — terceira auditoria: cópias internas em claro e restauro sem validação
A cópia "antes de atualizar" em `files/backups/` era JSON em claro e anulava o SQLCipher em repouso; agora é cifrada com `LocalFileCipher` (chave no Keystore, alias `finflow_local_files_master`) e as antigas são convertidas no arranque. O restauro passa por `BackupSanitizer` (só no restauro do utilizador — a migração de encriptação continua a usar `importFromJson` direto para não perder registos) e nunca desliga o bloqueio. PBKDF2 subiu para 600k.
Gotcha: ninguém lê ainda essas cópias internas (`AppUpdateManager.readPrivateBackup` existe mas não há UI).
Fonte: `SECURITY_AUDIT_2026-11-11.md` (secção "Terceira ronda", T1–T6 + pendentes).

## 2026-11-11 — pendentes da terceira auditoria implementados
Tempo de bloqueio configurável (`SessionLockPolicy.ALLOWED_TIMEOUTS_MS`, guardado em `financas_security_prefs`), autenticação ao exportar, restauro em transação, medidor de palavra-passe (`BackupPasswordPolicy`, mín. 10) e `PendingFloodGuard` na captura de notificações.
Gotchas: com o bloqueio ativo o `MainScaffold` sai da composição, por isso voltar de um seletor de ficheiros com bloqueio imediato perdia o fluxo — `expectExternalFlow()` dá 2 min de tolerância e tem de ser chamado antes de cada `launcher.launch`. No restauro, id igual só conta como duplicado se data, valor ou comerciante coincidirem.
Não testado em dispositivo. Fonte: `SECURITY_AUDIT_2026-11-11.md` (fim).

## 2026-11-24 — specs vivos, verificação formal TLA+/TLC e correção de 5 invariantes de segurança
Criados 7 specs vivos (`specs/`), 6 modelos formais TLA+ (`formal/tla/` + views `/statechart`), 2 suites de propriedades Kotlin (`SecurityFormalPropertiesTest`, `DomainAndSecurityInvariantsTest`) e a skill local `.agents/skills/verify-security/SKILL.md` (`./formal/verify.sh`).
Os modelos detetaram e motivaram 5 correções reais: quarentena automática em `AppContainer` quando `database.key` falta com BD cifrada existente; janela TTL de 10s em `SessionBackgroundClock.armExternalFlow` + fail-closed em `BiometricLockGate` quando `!isDeviceSecure`; allowlist exata `ALLOWED_PACKAGES` em `FinancialAppFilter` contra package spoofing; truncagem + guarda contra overflow de `Long` em `BankNotificationParser`; e sanitização direta de `ticker`/`units` em `BackupSanitizer`.
Fontes: `specs/README.md`, `formal/verify.sh`, `.agents/skills/verify-security/SKILL.md`.

## 2026-12-08 — Viagens (fase 17): esquema v9, separador em Análise
Nova tabela `trips` + `transactions.tripId` (migração 8→9, `9.json`), `TripSummaryCalculator` (total líquido de reembolsos, por categoria/subcategoria, por dia, antes vs. durante, orçamento) e lente "Viagens" em Análise com detalhe, editor e seletor de gastos. Decisão do utilizador: nada é atribuído automaticamente às viagens — os dados dele não têm padrão (contextos inconsistentes, pagamentos antecipados meses antes, totais de despesas partilhadas registados como um só movimento).
Gotcha: o restauro de backup passou a preencher `tripId` em movimentos duplicados ainda sem viagem — é assim que se ligam gastos existentes a viagens a partir de um ficheiro, sem duplicar.
Gotcha (adb no telemóvel): o teclado do OnePlus fica aberto depois de pesquisar e um toque "no movimento" cai numa tecla; fechar com BACK e confirmar `mWindowVisible=false` antes de tocar. O ecrã da app tem FLAG_SECURE (screenshots pretos) — ler com `uiautomator dump`.
Fonte: `contracts/CONTRACT-phase-17.md`.

## 2026-12-08 — Análise em Mês / Ano / Viagens (fase 18) e rotação sem bloqueio
A Análise tinha 8 separadores com blocos repetidos (12 meses e média mensal em Visão Anual e Evolução; categorias em No Quê, Visão Anual e no Início; comparação no Comparar e no Início). Ficou Mês (resumo com base de comparação + categorias com variação + secções), Ano (Anual + tendências) e Viagens. `MonthComparisonUi.deltaByCategory` dá a variação de todas as categorias (as listas `increases`/`decreases` só têm 5).
Gotcha: `selectAnnualYear` chamava `observeYearTransactions(ano)`, que trocava `cachedYearTransactions` e estragava a média mensal do mês global quando os anos diferiam; agora o Ano usa `cachedAllTransactions` (`buildMonthlyBars`).
Gotcha: rodar o ecrã recria a `MainActivity`, e o `onCreate` bloqueava sempre. Agora `onPause` com `isChangingConfigurations` marca uma passagem única (`SessionBackgroundClock.onUnlockedConfigurationChange`, janela de 5 s) consumida no `onCreate`; morte do processo continua a bloquear. O modelo `formal/tla/SessionLockAuth.tla` não cobre a rotação.
Fonte: `contracts/CONTRACT-phase-18.md`.

## 2026-12-08 — Viagens mais completas (fase 19)
`TripSummary` ganhou `byLeafCategory` (a categoria do próprio movimento), `duringPerDayCents` (só "durante" ÷ dias), `topDay` e `dayGroups` (com fase); `TripSummaryCalculator` ganhou `dailyBudgetLeftCents`, `suggestTripsForDay`, `compare` e `shareText`. Decisão: repartir pelas subcategorias tal como existem, sem agrupar por nomes (o utilizador tem subcategorias próprias de viagem e não se adivinha a que grupo pertencem).
Bug: `AddTransactionViewModel.saveTransaction` criava o `TransactionEntity` sem `tripId`, por isso editar um movimento tirava-o da viagem. Agora o estado do registo tem `tripId`/`trips` e a sugestão de viagem nunca é escolhida automaticamente.
Fonte: `contracts/CONTRACT-phase-19.md`.

## 2026-12-09 — Pendentes um a um e filtros dos Movimentos (fase 20)
A fila de pendentes mostrava a lista toda com um seletor de ~todas as categorias; agora é um de cada vez com 3 sugestões de `PendingCategorySuggester` (sugerida → mesmo comerciante → mais usadas do tipo) e "Outra…" em grupos → subcategorias. Os Movimentos tinham 3 filas de cápsulas sempre visíveis; passaram para um botão "Filtros" com etiquetas removíveis, e ganharam filtros de categoria e viagem.
Gotcha: escolher uma categoria grava-a no pendente (para o "Confirmar todos" a usar), o que recalcula as sugestões; a folha congela as sugestões de cada item quando o mostra, senão os botões trocavam de sítio debaixo do dedo.
Fonte: `contracts/CONTRACT-phase-20.md`.

## 2026-12-09 — Design sóbrio em toda a app (fase 21)
Havia 16 raios de canto diferentes (2 a 28 dp), emojis como ícones e títulos em Maiúsculas Em Cada Palavra ou TUDO EM MAIÚSCULAS. Ficou: `FinflowShapes.Card` (12) / `Control` (8) / `Sheet`, ícones `Icons.Outlined`, frases com maiúscula só no início e `FinflowTopBar` como barra única.
Gotcha: a conversão automática para minúsculas precisa de uma lista de nomes protegidos (Finflow, Android, Yahoo Finance, Trade Republic, Banco Invest…) e não deve tocar em `CategoryTranslator.kt` — os nomes das categorias são dados do utilizador. Os testes instrumentados (`androidTest`) procuram textos exatos e já estavam desatualizados desde a fase 18 (lentes antigas da Análise); só compilam, não correm sem emulador.
Fonte: `contracts/CONTRACT-phase-21.md`.

## 2026-12-24 — Redesenho "Blocos" (fase 22)
Só os composables foram refeitos; ViewModels, base de dados e cálculos ficaram. Componentes comuns em `Blocks.kt` e `BlockDialogs.kt`; cores em `BlockColors.kt` (uma por categoria-mãe, `BlockPalette.forCategory`). A área dos blocos vem de `TreemapLayout` (puro, testado) e a meta do Início de `HomeTargetResolver`, que nunca inventa um valor.
Gotcha: os testes instrumentados foram adaptados aos textos novos mas só compilam; ninguém os correu.
Fonte: `contracts/CONTRACT-phase-22.md`, `docs/INVENTARIO_FUNCIONALIDADES.md`.

## 2026-12-24 — Quatro designs com as mesmas funcionalidades (fase 22)
`AppDesign` (BLOCKS, CLASSIC, STATEMENT, LEVEL) escolhe cores (`DesignColors`), paleta (`BlockColors`), formas e letra. As funcionalidades ficam num sítio só: `HomeFeatures` junta dados e ações do Início e cada `Home*.kt` só desenha; os outros ecrãs mudam pelas peças comuns (`Blocks.kt`, `DesignShares.kt`). Uma função nova entra em `HomeFeatures` e tem de ser desenhada nos 4.
Logótipo: um `activity-alias` por design, trocado em `onStop` (`LauncherIconSwitcher`). A classe passou a `FinflowActivity` e o alias do design inicial ficou com o nome antigo `.MainActivity`, para o atalho no ecrã principal sobreviver à atualização.
Gotcha: a Demo não declara o leitor de notificações (`app/src/demo/AndroidManifest.xml`) porque o Play Protect bloqueia a instalação por ficheiro. `aapt2 dump badging` não lista os alias como `launchable-activity`; confirmar com `dump xmltree`.
Fonte: `contracts/CONTRACT-phase-22.md`.

## 2026-12-24 — Globo das viagens (fase 22)
Os países de uma viagem são as bandeiras do campo `emoji` (`Countries.inEmoji`, até 4), por isso não houve mudança de esquema. Os marcados à mão ficam em `UserProfileStore.visitedCountriesFlow` e vão no backup (`visitedCountries`).
Mapa: `assets/world_borders.txt`, simplificado de Natural Earth 1:50m (domínio público, nvkelso/natural-earth-vector), coordenadas em 1/20 de grau e lados partilhados entre vizinhos. Projeção em `GlobeProjection`, sem rede nem bibliotecas.
Gotcha: o Natural Earth mostra quem controla o território, não uma posição legal (ex.: Crimeia); os testes do globo leem o ficheiro real.

## 2026-12-24 — Cópia automática diária (fase 23)
`AutoBackupManager` (puro, testado) + `AutoBackupJobService` com o `JobScheduler` do Android, sem dependências nem autorizações novas. O trabalho verifica de 8 em 8 h e só grava se passaram 20 h; a app também verifica ao abrir. Depois de reiniciar o telemóvel, volta a agendar quando o processo arranca (abrir a app ou o leitor de notificações).
Proteções: ficheiro novo com data em cada cópia, relido e comparado; nunca grava com 0 movimentos; não apaga cópias antigas se os movimentos caírem para menos de metade; só apaga as que criou.
Gotcha: o Google Drive já aceita `OPEN_DOCUMENT_TREE` (raiz com `FLAG_SUPPORTS_IS_CHILD`), confirmado num telemóvel com Android 17.
Fonte: `contracts/CONTRACT-phase-23.md`.

## 2026-12-24 — Código gerado para as cópias
A cifra (AES-256-GCM) não era o ponto fraco; a palavra-passe era. `BackupCode` gera 26 caracteres base32 Crockford (130 bits, `SecureRandom`) e o PBKDF2 sobe para 2 milhões de repetições. Argon2id ficou de fora por exigir bibliotecas na app e no dashboard.
O código com hífens é a própria palavra-passe do formato v1, por isso versões antigas e o dashboard abrem estas cópias se for colado tal como aparece. `BackupCrypto.open` normaliza o que se escreve à mão.

## 2026-12-24 — Aberturas e passagens por design (fase 24)
Tudo em `ui/motion/`: `DesignOpenings.kt` (Canvas, um relógio de entrada e um de saída), `DesignPassages.kt` (separadores, meses, Conta) e `MotionStages.kt` (curvas puras, testadas). Sem bibliotecas novas. Um design novo tem de ser acrescentado aos `when` destes ficheiros.
Os valores animados são lidos só na fase de desenho, para não recompor os ecrãs a cada fotograma. O Compose reduz a duração a zero quando o Android tem as animações desligadas.
