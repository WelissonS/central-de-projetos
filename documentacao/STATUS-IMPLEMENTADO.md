# STATUS-IMPLEMENTADO — CENTRAL DE PROJETOS

Inventário inicial 2026-12-16. Base de código auditada: `24512b3780d56175c0594ba41353292766444ccc` (v1.4.0-dev); estável `9c073e0d31856c152036ecdac62a1708f5913a99`. O commit inicial desta documentação não muda código funcional. Repositório público, branch padrão main; 55 commits experimentais à frente da estável, nenhum atrás antes desta documentação. A branch de preservação aponta à estável. Revalidar HEAD e CI em toda consulta; este é um retrato, não uma consulta em tempo real.

## 1. Como interpretar as evidências
**Código existente** não prova uso real. **Teste sintético** não é teste em dispositivo; **compilação** não é publicação; **entrega de APK debug** não é release oficial; **relato do titular** é evidência textual, não telemetria. Ausência de evidência = pendente/desconhecido, não sucesso nem zero. Não há auditoria de segurança de produção. O README anterior descreve v1.1.0 e serve de histórico, não versão atual.

## 2. Versões e módulos reais
| Componente | Situação comprovada | Evidência / limite |
|---|---|---|
| PWA estável 1.3.1 build 03 | Código preservado em main e preservacao-v1.3.1-build03 | [commit](https://github.com/WelissonS/central-de-projetos/commit/9c073e0d31856c152036ecdac62a1708f5913a99); Pages existente descrito em docs/MIGRACAO-PRIVADA.md; não houve nova publicação nem verificação direta do site neste inventário |
| PWA experimental 1.4.0 build 14 | Código e CI aprovados | app.js, storage.js, ui-extra.js, index.html, style.css, sw.js (cache central-1.4.0-build14); não publicar nem confundir com instalada |
| Laboratório WebView 0.0.1 | APK debug separado e ensaio básico relatado | app.centralprojetos.lab; docs/ANDROID-LAB.md, TESTE-ANDROID-LAB.md; CI 49423461168; sondagem de APIs não é prova de todas |
| Prévia funcional 0.1.0 | APK debug entregue; ensaio parcial relatado | app.centralprojetos.preview, Android 8+, CI 49454924518; WebView/SAF, senha fictícia e ZIP de teste; não comprova restauração total |
| Laboratório de segurança 0.0.1 | APK debug entregue e biometria básica confirmada pelo titular | app.centralprojetos.securitylab, API30+, CI 49462430771; criptografia por operação/Keystore, gravação/leitura de marcador após reabrir, bloqueio; PIN, cancelamento e modo avião não confirmados |
| android-identity | Biblioteca Java Android compilada, testes JVM aprovados | Credential Manager, AuthorizationClient, nonce, isolamento por sub, verificador Nimbus, cache JWKS, NativeIdentitySession, vínculo cifrado, SQLite; sem OAuth real, Activity de produção, Drive ou validação do fluxo Google em aparelho |
| Prévia nativa offline 0.2.0 | APK debug entregue, teste em aparelho pendente | app.centralprojetos.offlinepreview, API30+, CI 49549662530; projetos fictícios, biometria e SQLite; não é migração nem login Google |
| CP-Integration | Contrato v0.1 preliminar, leitores de manifesto/snapshot testados sinteticamente | integration/; nenhuma origem real integrada |
| Atualizador interno | Validação de manifesto e artefato sintético | updates/update-policy.mjs; sem download real, PackageInstaller ou canal oficial |

## 3. PWA: funcionalidades existentes e restrições
- Cadastro de projetos com projeto 00 próprio, IDs estáveis, ficha, campos personalizados, contas/serviços/credenciais, abas, navegação, versões, histórico, arquivos, próximos passos e exportação de continuidade TXT/JSON. Interface compacta escura, link e cópia de identificadores. Acesso confiável opcional e bloqueio por inatividade documentados. Ver app.js e histórico de builds.
- Local-first IndexedDB central-projetos-v1, PBKDF2-SHA256 600.000 e AES-256-GCM, IV aleatório; senhas mestras e portão de backup da PWA permanecem como implementados. Pasta autorizada com marcador de identidade, documentos ENC, resumo TXT/PNG e versões anteriores; ZIP de estado com verificação CRC/hash e recuperação seletiva. Arquivos originais manuais não são criptografados automaticamente. Backup local não protege contra perda do aparelho. Dependência de origem HTTPS, suporte a permissões/seleção de pasta e perfil do navegador.
- Medição da pasta autorizada por projeto/categoria, orçamento gerencial, maiores arquivos, duplicatas por hash e sugestões sem exclusão automática. No modo ZIP manual não há medição física real de pasta. Limites e formatos estão no README e storage.js; não equivalem a espaço reservado.
- Monitoramento/caixa de entrada privada/vínculos e observações da 1.3.x, interface e comando universal. Consulta/observação existente não prova configuração externa, dados atuais ou integração contínua; sem autorização para operar nas origens.
- Experimental 1.4.0 builds 01–14: diretório local de contas, padrão/exclusiva e remoção segura de padrão, setup privado em lote revisado, inventário de cotas datado, cache cifrado, catálogo de recursos, descoberta de repositórios privados e sugestões sujeitas a revisão, associações de múltiplos repos/recursos, atribuição de consumo, projeções conservadoras e preflight R2, painel tablet e distinção “Não medido”. Limites administrativos são políticas, não franquia garantida nem enforcement de servidor. Valores de referência devem ser revalidados antes de uso; não inferir consumo real.
- Pacote .cpbackup autenticado e ZIP, restauração/recuperação com guardas de destino/identidade, prevenção de duplicação/sobrescrita e detecção de no-op, testes de compatibilidade com envelope/ZIP sintético gerado pela estável. Não comprovada restauração real em novo aparelho. Exportador scripts/exportar-shell.mjs verifica nove assets e SHA-256; exporta código, não dados. UI simulada não comprova navegador/tablet. Ver tests/VALIDACAO.md.

## 4. Android: arquitetura e evidências
- android-lab: teste de contexto seguro, PBKDF2/AES-GCM, adulteração e IndexedDB; relato anterior de persistência básica. Sem rede, ponte de dados ou cofre. Android 8+ no laboratório/prévia inicial. android-preview: shell experimental exportado, sem SW, WebView local restrita, ZIP SAF explícito de até 8 MiB, proteção contra confirmação de revisão errada, integrações desativadas. Titular relatou instalação, senha fictícia, backup, acesso ao painel, cadastro e novo backup; reinstalação relatada não é prova de recuperação.
- android-security: BiometricPrompt CryptoObject, chave AES Keystore por operação, AtomicFile privado, FLAG_SECURE, bloqueio e cancelamento por ciclo de vida, sem rede ou segredos reais. Relato textual em 14/12 à noite no Acre: impressão digital, leitura do registro cifrado anterior após fechar/reabrir e bloqueio novamente; captura indisponível. Não afirmar PIN/credencial alternativa, modo avião, cancelamento, invalidação de chave ou hardware-backed como testados.
- android-identity: IdentityGate exige desafio de uso único e sub verificado, separa desbloqueio e grant drive.file/openid, recusa conta divergente/escopo excessivo/replay. GoogleNativeAdapter compila com SDKs oficiais. GoogleTokenVerifier usa Nimbus 10.11.1 para RS256, kid, iss/aud/azp, exp/iat/nonce/sub; GooglePublicKeys consulta endpoint fixo HTTPS sem redirecionamento, cache limitado e rotação. Testes de chaves e transporte fictícios; rede Google, OAuth e Play Services no aparelho ainda não comprovados. NativeIdentitySession liga identidade e Keystore, chave de dados aleatória 256-bit, AtomicFile e leitura após biometria; não há Activity de produção. Nenhuma conta real conectada.
- NativeRevisionStore e RevisionCrypto: SQLite Android privado, cada revisão imutável com ciphertext AES-GCM ligado por AAD a sub/revisão/predecessor, hash/cadeia, transação, conflito de revisão e bloqueio; corrupção lança erro em vez de apagar automaticamente. Limite provisório de 64 revisões de até 256 KiB; metadados técnicos não cifrados, sem compactação, confirmação remota, proteção contra rollback integral ou recuperação de chave. I/O síncrono e testes instrumentados pendentes; JVM testa criptografia, não SQLite Android.
- android-offline: UI nativa de laboratório separada, utiliza as mesmas fontes BindingPayload/RevisionCrypto/NativeRevisionStore; identidade fixa exclusivamente fictícia, 12 projetos gerados sem campo livre, estados Planejado/Em desenvolvimento/Concluído, salvar sem ZIP, indicador de revisão local e Drive desativado, bloqueio ao sair, duas autenticações na ativação e abertura. Não há INTERNET/WebView/Google/Drive, migração ou dados reais. Limite 64 revisões. APK original entregue em 15/12: versionCode 1, minSdk30 target35, único USE_BIOMETRIC; artefato 16882649959, APK 20907 bytes, SHA-256 6ebd3b8a5f96b58c740b97a3ae2347b5e7c615dea4dcd35ae3470c5f51c136e0, assinatura v3 debug e integridade registradas em android-offline/README.md. Build posterior 49588078663 também passou, mas tem outro certificado debug; não substituir instalação nem confundir os hashes. Artefatos CI são efêmeros; verificar disponibilidade e identidade antes de oferecer download. Nenhum retorno de uso da 0.2.0 registrado até esta auditoria.

## 5. Sincronização, integração e atualização
- sync/sync-policy.mjs: política pura de agenda/estado, sem rede: autorização, bloqueio, conectividade, orçamento, backoff, operação pendente e confirmação de backup. Intervalos propostos 5 min em primeiro plano, 30 min segundo plano adiável, consulta APK 6 h, backup após alteração. Cache diferencia última observação e consulta; sem WorkManager integrado nem promessa 24h.
- sync/sqlite-outbox.mjs: Node22 SQLite em laboratório, transação revisão+pendência, CAS predecessor, idempotência e recibo sintético associado; 100 revisões/16 MiB, 2 MiB por revisão. Não é runtime Android nem recibo remoto autenticado. Android possui seu protótipo separado acima.
- integration/cp-snapshot.mjs e cp-manifest.mjs: formato técnico fictício, limites, campos/aliases autorizados, data/escopo/cobertura, conflito/duplicata/sobreposição, manifesto e versão instalada separados. Não agrega consumo ou prova origem; JSON.parse ainda não detecta chaves duplicadas textuais; sem transporte, persistência, cursor, UI ou ingestão real. CP-INTEGRATION v0.1 não é contrato formal aprovado por todos os produtores.
- updates/update-policy.mjs: manifesto assinado ECDSA P-256, confiança fixada, validade, package/cert/versionCode monotônico, tamanho/hash e referência; artefato sintético nunca autoriza instalação. Sem download/API real, assinatura de release, instalador, migração ou atualização ativa.
- Opção Visual 01: maquete estática e especificação em docs/design/, aprovada como referência, não layout definitivo implementado.

## 6. Testes automatizados verificados
Última CI geral anterior à documentação: [49588078662](https://github.com/WelissonS/central-de-projetos/actions/runs/49588078662), SHA `24512b3780d56175c0594ba41353292766444ccc`, success, logs consultados. 275 verificações reportadas nas suítes abaixo, sem somar builds ou reexecuções. Todos os números são contagens de verificações reportadas, não cobertura de produção.
| Suíte | Aprovadas |
|---|---:|
| UI simulada | 19 |
| Quotas | 23 |
| Pacote WebCrypto | 14 |
| Compatibilidade estável/experimental | 7 |
| Laboratório fonte/crypto | 8 |
| CP snapshot | 35 |
| CP manifest | 25 |
| Atualizador sintético | 20 |
| Sync policy | 31 |
| SQLite outbox Node | 25 |
| IdentityGate JVM | 26 |
| BindingPayload JVM | 13 |
| RevisionCrypto JVM | 19 |
| Catálogo fictício offline | 10 |

CI também fez checks JS e exportação do shell estável/experimental. CI criptográfica [49467786248](https://github.com/WelissonS/central-de-projetos/actions/runs/49467786248) success; evidência numérica anterior [49466984637](https://github.com/WelissonS/central-de-projetos/actions/runs/49466984637): 25 token + 23 JWKS. Compilação Android [49467786236](https://github.com/WelissonS/central-de-projetos/actions/runs/49467786236) success. Nova prévia [49549662530](https://github.com/WelissonS/central-de-projetos/actions/runs/49549662530) e recompilação [49588078663](https://github.com/WelissonS/central-de-projetos/actions/runs/49588078663) success. O próximo commit documental deverá ter sua própria CI geral verificada sem presumir sucesso.

## 7. Problemas corrigidos e pendências
- PWA: cache desatualizado, bloqueio de permissão/backup repetido, duplicidade de IDs, remoção de conta padrão, destino de recuperação e no-op: correções registradas em commits e tests/VALIDACAO.md, não garantia de todo comportamento real.
- Android: sdkmanager ausente/ambiente, APIs Java incompatíveis, insets, Maven 429, aapt2 minSdkVersion, AtomicFile.exists não público, Maven plugin HTTP 429 contornado por espelho oficial Google e hash fixo, tratamento de corrupção SQLite e limpeza de chave após falha de fechamento. Falhas e correções preservadas em histórico e docs de módulos.
- Ainda pendentes: ensaio 0.2.0 em aparelho; testes nativos de persistência, cancelamento, PIN, offline e concorrência; integração UI e worker/ciclo de vida; recuperação independente e portabilidade de chave; migração de PWA; OAuth oficial, assinatura durável, autorização Drive, seleção e isolamento real de pastas, sync multiaparelho, WorkManager, atualizador completo; testes de navegador/recuperação reais, revisão segurança, privacidade e custo.
- Não configurados neste trabalho: conta Google real, credenciais, releases, fontes externas ou novos serviços. Repositório permanece público; privatização é planejada, não realizada. Nenhuma despesa nova autorizada. Não afirmar zero de consumo real de contas sem painel.
- Documentos de detalhe preservados em docs/, android-*/README.md e tests/VALIDACAO.md; ver índice de requisitos no planejamento e histórico completo em CONTINUIDADE.

## Adendo de 16/12/2026 — continuidade interativa
A estrutura documental do commit `7c852ac5400744aa9432542efaa09d08d56db73f` foi relida e validada; CI geral [49799806901](https://github.com/WelissonS/central-de-projetos/actions/runs/49799806901) concluída com sucesso. Nova regra de entrega: botão **Continuar desenvolvimento** no fim de cada etapa, após relatório, testes e próxima etapa, enviando `Continue`; em interfaces sem suporte, comando digitado. Regra registrada em AGENTS.md e README, aplicável à conversa, sem mudança funcional em PWA/APK. A renderização e o clique dependem da interface; não há teste automatizado GitHub da interação da conversa. CI deste adendo pendente na redação, verificar após o commit. Nenhum novo resultado de ensaio 0.2.0 registrado.

## Adendo de 16/12/2026 — modelo de novos projetos
CI documental [49837064248](https://github.com/WelissonS/central-de-projetos/actions/runs/49837064248) do commit `23333001daa2944d770a6455d41aa8197974fb7e` confirmada aprovada. O prompt universal existente foi atualizado para v0.4 com estrutura documentacao/ (quatro arquivos), AGENTS.md, README, comandos e botão de continuidade com fallback manual. Novo documento docs/MODELO-CONTINUIDADE-NOVOS-PROJETOS.md define requisito, critérios e fronteira de autorização. Modelo textual pronto; gerador/interface de novos projetos ainda pendente. Nome mantido “Continuar desenvolvimento” como padrão vigente, sem renomear o botão. Sem alteração funcional, nenhum teste novo de aparelho. CI deste adendo a verificar.

## Adendo de 16/12/2026 — prompt padrão v0.5
CI [49838030978](https://github.com/WelissonS/central-de-projetos/actions/runs/49838030978) do commit `2840a1d49b1c07c2c6a841cc70d3d288d16101e3` aprovada. Modelo textual v0.5 detalha tecnologias e metodologia, elimina campo de ideia a preencher previamente e termina solicitando descrição livre; pesquisa de ferramentas pertinentes ocorre depois da resposta. Catálogo e disponibilidade real não presumidos. Modelo e requisitos do gerador atualizados; UI ainda não implementada, sem novo teste de aparelho. CI deste adendo a verificar.

## Adendo de 16/12/2026 — organização e catálogo evolutivo v0.6
CI [49839927817](https://github.com/WelissonS/central-de-projetos/actions/runs/49839927817) de `28ef95db8b8777281e661e5f5772b53e4fb09f6a` aprovada. Prompt v0.6 e perfil atualizados: APK/site espelhado quando pertinente, pasta exclusiva por projeto sob "Central de Projetos" no Drive, APIs/serviços declarados e geração futura a partir do catálogo evolutivo observado com evidências. Documentação pronta; inventário de contas/APIs real, observação dinâmica e gerador ainda não integrados. Sem criação de pastas Drive, acesso a Libris, nova API ou teste de aparelho. CI deste adendo a verificar.

## Adendo — 16/12/2026, recuperação portátil
Base documental 2195a2e: CI 49841210106 confirmada. Implementado RecoveryEnvelope em android-identity: protótipo JVM AES-256-GCM, segredo dedicado aleatório, vínculo de versão/subject/cofre, candidato condicionado à autenticação de revisão e destino declarado vazio. Sem escrita, UI, Android real, transferência, rotação ou restauração completa. Teste RecoveryEnvelopeTest adicionado à CI geral; resultado desta alteração pendente. Prévia 0.2.0 continua sem confirmação de aparelho. Ver docs/RECUPERACAO-PORTATIL.md.

## Adendo — 16/12/2026, robustez SQLite
Recuperação 44c8e22: CI geral 49965972229 (27/27), identidade Google 49965972054 e compilação Android 49965972133 aprovadas. A04: NativeRevisionStore reforçado com validação de tipos/comprimentos, vínculo aberto e serialização por instância. Testes SQLite Android instrumentados escritos; workflow compila e executa em emulador API35; estado da CI deste commit pendente. Sem evidência de execução em aparelho ou perda de energia. Sem alteração de schema, PWA, dados reais ou APK instalado. Worker ainda pendente. Ver docs/SQLITE-ANDROID-TESTES.md.

## Adendo — correção da instrumentação Android
Base bbd16b4: validações geral 49966629591, Google 49966629583 e prévia offline 49966629670 aprovadas. CI 49966629636: biblioteca e APK instrumentado compilaram; execução falhou antes dos testes (pré-requisitos silenciosos, causa específica desconhecida). Corrigido script de ambiente e diagnósticos, sem mudança de código SQLite ou schema. CI nova pendente. Prévia recompilada não é atualização autorizada e teste físico 0.2.0 permanece pendente.

## Adendo — fila de I/O nativa
Base 39ae5f6: CI Android 49967184676 confirmada nos logs, CP_SQLITE_PASS=32, todas as três CIs aprovadas. LocalIoQueue integrado a NativeIdentitySession: abertura/leitura/gravação/fechamento em executor serial, uma operação em voo, bloqueio imediato lógico, supressão de callback obsoleto e limpeza de cópias, encerramento em ordem. Uma gravação já iniciada pode confirmar; host deve reler e limpar UI/cópias. Testes JVM determinísticos e CI deste commit pendentes; não é teste de Activity ou aparelho físico. Sem PWA/APK entregue/Google/Drive real. Ver docs/FILA-IO-ANDROID.md.

## Adendo — testes de concorrência da fila
Base 06f394b: CI 49967957859 (20/20 fila JVM), 49967957878 (32/32 SQLite), 49967957868 (Google) aprovadas. Criada NativeQueueChecks com 26 verificações adicionais no Android, executor real, latches e SQLite: leitura durante lock, callback postado descartado, escrita enfileirada cancelada, escrita iniciada pode confirmar e é relida após reabertura, buffers limpos, fechamento serial. CI nova pendente; sem prova de Activity/biometria/aparelho físico, sem alteração do app ou dados reais.

## Adendo — retenção local A04
Base 5c29f1b: CI geral 49968743678, Google 49968743575 e Android 49968743641 aprovadas; logs confirmam CP_QUEUE_PASS=26 e CP_SQLITE_PASS=58. Implementado LocalStorageStatus, contagem/bytes autenticados na cadeia e API assíncrona, aviso provisório aos 48, limite de 64 sem apagar histórico. Testes JVM e instrumentados adicionados, CI nova pendente. Exportação cifrada planejada, não implementada; sem UI, rede ou mudança de schema. Ver docs/RETENCAO-LOCAL.md.
