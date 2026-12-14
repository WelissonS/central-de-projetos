# Próximos passos — Central de Projetos Android e piloto Libres
Data: 2026-12-14. Planejamento aprovado para desenvolvimento paralelo, sem alteração de projetos de origem. Numeração de etapas indicativa; não são builds concluídos.

## Etapa A — Preservar a base atual
- Manter main e a instalação estável intactas. Conferir HEAD experimental e CI, revisar recuperação, migração e pendências de navegador/tablet com dados sintéticos; não depender do cofre real.
- Inspecionar a estrutura PWA atual e identificar interface e regras reaproveitáveis. Comparar Kotlin/Android nativo e reaproveitamento da interface com ponte nativa (ex.: Capacitor), verificar toolchain, build, segurança da ponte, disponibilidade e custo. Não escolher stack sem análise.
- Definir identificador de pacote, versionamento, assinatura e estratégia de migração sem sobrescrever dados locais da PWA. Não inventar identificadores já existentes. Primeiro APK isolado, sem chaves reais, serviço pago ou dependência de outro aplicativo.
- Critério: build instalável verificado, interface e armazenamento local sintético; nenhuma perda de dados nem alteração da versão estável.

## Etapa B — Núcleo Android e contrato de integração
- Preparar banco/índice local (SQLite/Room ou alternativa compatível), fontes por conta e projeto, armazenamento por dispositivo, referências de credenciais e perfil tecnológico.
- Formalizar schema CP-Integration v1 e fixtures sintéticas compatíveis com o documento v0.1; importação local em modo prévia, validação, deduplicação, isolamento e trilha de origem. Testar versão desconhecida, dados ausentes, segredos, tamanho, formatos inválidos e cobertura.
- Criar adaptador de leitura sem depender da disponibilidade do Libres. Não exigir ContentProvider no primeiro APK. Não antecipar escrita em origens.
- Critério: a Central importa um manifesto e snapshots sintéticos e monta uma ficha técnica sem alteração da origem.

## Etapa C — Google e sincronização
- Identidade Google e autorização Drive separadas; selecionar conta e pasta mãe real por ID. A busca anterior não localizou a pasta na conexão disponível; confirmar com titular quando necessário, não criar duplicata.
- Pilotar somente leitura e testar permissões efetivas; depois, autorização separada de escrita restrita a Gerenciamento Central. appDataFolder para bootstrap, snapshots versionados e sincronização com conflitos e integridade, recuperação criptografada em segundo dispositivo. Não assumir que login transmite chave do cofre.
- Critério: duas instalações autorizadas recuperam configuração; testes negam escrita, alteração de permissões e exclusão de arquivos de origem. Sem cobrança e sem uso de dados reais até segurança comprovada.

## Etapa D — Primeiro piloto com Libres
- Libres ainda está na configuração anterior ao primeiro APK. Ele prossegue seu próprio cronograma. Preparar apenas pontos de extensão e documentação; não condicionar sua entrega à Central.
- Após APK funcional e autorização específica, receber relatório técnico e manifesto/snapshot sintético do Libres. Confirmar packageId, versão, identidade do repositório e interfaces reais. A Central não escreve em Libres.
- Validar importação local, posteriormente leitura dos arquivos aprovados no Drive. ContentProvider protegido é evolução opcional após compatibilidade e revisão. Não trocar assinatura nem solicitar acesso a arquivos pessoais.
- Critério: primeiro intercâmbio validado e rastreável, os aplicativos funcionam independentemente, sem alteração dos dados de origem.

## Etapa E — Gestão e conhecimento
- Integrar métricas Android, Drive, GitHub, Cloudflare, Render e IA conforme autorização e evidência. Distinguir observações, estimativas, franquias e desconhecidos; orçamento zero; controle preventivo nos próprios apps.
- Evoluir cofre global, vínculos, perfil de desenvolvimento, biblioteca e consulta técnica privada. Meu Inventário só entra após sua finalização/entrega aprovada.
- Publicar somente depois de critérios de segurança, migração, backup, recuperação e compatibilidade; não contratar serviços ou provisionar recursos cobrados sem autorização expressa.

## Regra de coordenação
Cada projeto tem seu ciclo e código próprios. A Central prepara o consumidor com dados fictícios e o Libres prepara o produtor de metadados. O contrato versionado é o ponto de encontro. Qualquer alteração futura nele deve preservar compatibilidade ou ser negociada antes da implementação. Nenhum código de origem, credencial ou conteúdo privado será copiado para o repositório público.
