# Próximos passos — Central de Projetos Android e piloto Libris
Data: 2026-12-14. Planejamento aprovado para desenvolvimento paralelo, sem alteração de projetos de origem. Numeração de etapas indicativa; não são builds concluídos.

## Etapa A — Preservar a base atual
- Manter main e a instalação estável intactas. Conferir HEAD experimental e CI, revisar recuperação, migração e pendências de navegador/tablet com dados sintéticos; não depender do cofre real.
- Inspecionar a estrutura PWA atual e identificar interface e regras reaproveitáveis. Comparar Kotlin/Android nativo e reaproveitamento da interface com ponte nativa (ex.: Capacitor), verificar toolchain, build, segurança da ponte, disponibilidade e custo. Não escolher stack sem análise.
- Definir identificador de pacote, versionamento, assinatura e estratégia de migração sem sobrescrever dados locais da PWA. Não inventar identificadores já existentes. Primeiro APK isolado, sem chaves reais, serviço pago ou dependência de outro aplicativo.
- Critério: build instalável verificado, interface e armazenamento local sintético; nenhuma perda de dados nem alteração da versão estável.
- Incluir fundação do atualizador interno antes da primeira distribuição funcional, sem depender de navegador para download/instalação, com canal oficial desligado até testes. Ver ATUALIZADOR-ANDROID.md. Laboratório offline permanece separado.

## Etapa B — Núcleo Android e contrato de integração
- Preparar banco/índice local (SQLite/Room ou alternativa compatível), fontes por conta e projeto, armazenamento por dispositivo, referências de credenciais e perfil tecnológico.
- Formalizar schema CP-Integration v1 e fixtures sintéticas compatíveis com o documento v0.1; importação local em modo prévia, validação, deduplicação, isolamento e trilha de origem. Testar versão desconhecida, dados ausentes, segredos, tamanho, formatos inválidos e cobertura.
- Criar adaptador de leitura sem depender da disponibilidade do Libris. Não exigir ContentProvider no primeiro APK. Não antecipar escrita em origens.
- Critério: a Central importa um manifesto e snapshots sintéticos e monta uma ficha técnica sem alteração da origem.

## Etapa C — Google e sincronização
- Identidade Google e autorização Drive separadas; selecionar conta e pasta mãe real por ID. A busca anterior não localizou a pasta na conexão disponível; confirmar com titular quando necessário, não criar duplicata.
- Pilotar somente leitura e testar permissões efetivas; depois, autorização separada de escrita restrita a Gerenciamento Central. appDataFolder para bootstrap, snapshots versionados e sincronização com conflitos e integridade, recuperação criptografada em segundo dispositivo. Não assumir que login transmite chave do cofre.
- Critério: duas instalações autorizadas recuperam configuração; testes negam escrita, alteração de permissões e exclusão de arquivos de origem. Sem cobrança e sem uso de dados reais até segurança comprovada.

## Etapa D — Primeiro piloto com Libris
- Segundo o relatório de 14/12/2026, Libris já compilou APKs debug internos; validação em aparelho real e release oficial pendentes. A integração não está ativa. Ele prossegue seu próprio cronograma. Preparar apenas pontos de extensão e documentação; não condicionar sua entrega à Central.
- Após validar o primeiro APK funcional e mediante autorização própria, alinhar identificador estável e schema com o Libris; testar manifesto/snapshot local sintético, sem exigir acesso a repo privado ou Drive real. Confirmar packageId, versão, identidade do repositório e interfaces reais. A Central não escreve em Libris.
- Validar importação local; quando Drive real estiver pronto, confirmar conta/IDs e ler apenas arquivos aprovados na pasta 07 - Integração com a CENTRAL DE PROJETOS, criada pelo produtor. Testar revogação, escape, escrita negada, retenção e conflitos. A projeção é opcional; usar adaptadores independentes para GitHub, Drive, site e serviços efetivos. ContentProvider protegido é evolução opcional após compatibilidade e revisão. Não trocar assinatura nem solicitar acesso a arquivos pessoais.
- Critério: primeiro intercâmbio validado e rastreável, os aplicativos funcionam independentemente (inclusive com a CENTRAL DE PROJETOS desinstalada), sem alteração de código, dados, permissões ou recursos de origem.

## Etapa E — Gestão e conhecimento
- Integrar métricas Android, Drive, GitHub, Cloudflare, Render e IA conforme autorização e evidência. Distinguir observações, estimativas, franquias e desconhecidos; orçamento zero; controle preventivo nos próprios apps.
- Evoluir cofre global, vínculos, perfil de desenvolvimento, biblioteca e consulta técnica privada. Meu Inventário só entra após sua finalização/entrega aprovada.
- Publicar somente depois de critérios de segurança, migração, backup, recuperação e compatibilidade; não contratar serviços ou provisionar recursos cobrados sem autorização expressa.

## Regra de coordenação
Cada projeto tem seu ciclo e código próprios. A Central prepara o consumidor com dados fictícios e o Libris prepara o produtor de metadados. O contrato versionado é o ponto de encontro. Qualquer alteração futura nele deve preservar compatibilidade ou ser negociada antes da implementação. Nenhum código de origem, credencial ou conteúdo privado será copiado para o repositório público.

## Alinhamento de observação e preservação
A CENTRAL DE PROJETOS não controla aplicativos, não provisiona recursos para eles e não aplica suas recomendações. Preservar no próprio espaço evidências de desenvolvimento e de uso separadas, versões oficiais e links, decisões, falhas e testes. GitHub com cursor/commit; Drive com arquivos autorizados e IDs; APK com versão própria; site com publicação comprovada. Backups de conhecimento, de código autorizado e de recuperação não são equivalentes; testar integridade e restauração própria. Não copiar acervos pessoais ou credenciais. A integração voluntária é revogável e não exige SDK; o consumidor pode evoluir com dados sintéticos sem bloquear o produtor. Ver seção 17 do planejamento mestre.

## Evidência e continuidade Android
Laboratório 0.0.1 executado pelo titular: diagnóstico básico e persistência aprovados nas capturas. Prévia funcional separada em android-preview/ reutiliza base 1.4.0/14, com backup manual via SAF, sem rede e dados fictícios. Build e ensaio do portão/ZIP ainda necessários. Não autoriza alterar a PWA ou privatizar o repositório.

## Prioridade revisada após ensaio 0.1.0
Titular relatou sucesso na instalação, abertura, criação de senha fictícia, ZIP de teste, entrada no painel, cadastro e novo backup; relatou reinstalação/abertura sem detalhes suficientes para comprovar restauração ou persistência de todo cadastro. Substituir portão manual no futuro Android: identidade Google, biometria/credencial nativa, armazenamento cifrado e recuperação, outbox e cache offline; depois sincronização Drive própria e acompanhamento incremental autorizado. Não repetir ensaio idêntico sem mudança relevante. Ver IDENTIDADE-SINCRONIZACAO-ANDROID.md. Prévia e PWA preservadas.
