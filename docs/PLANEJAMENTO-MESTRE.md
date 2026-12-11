# Planejamento mestre — Central de Projetos
## Biblioteca de Infraestrutura Reutilizável e gestão do ecossistema
Status: proposta arquitetural incorporada ao planejamento; implementação futura. Não é autorização para implantação, contratação, cópia de segredos ou alteração de projetos de origem.

### 1. Princípios e prioridades
- Concluir, testar e estabilizar a versão 1.4.0 antes de ampliar seu escopo funcional. Manter a versão instalada e os backups protegidos.
- A Central é catálogo, painel de gestão, base de conhecimento e gerador de infraestruturas. Cada projeto mantém código, dados, recursos, credenciais, ciclo de vida e execução independentes. A Central não é dependência obrigatória de execução dos novos aplicativos.
- Orçamento autorizado de novas despesas: R$ 0,00. Recursos existentes com faturamento habilitado não equivalem a autorização de excedentes. Nenhuma assinatura, compra de créditos, migração paga ou operação potencialmente cobrável sem aprovação expressa e específica. Alertas e limite do cartão não constituem teto de faturamento.
- Integrações de origem inicialmente somente leitura. Nenhuma implantação, alteração de banco, configuração ou código de origem sem autorização própria. A integração prevista na Fase 7 do Meu Inventário é um ponto de entrega, não um bloqueio para desenhar a biblioteca; não antecipar ou interromper o trabalho desse projeto.
- Separar código reutilizável de dados pessoais, credenciais, configurações de produção e identificadores privados. O repositório público da Central contém apenas arquitetura genérica, documentação pública e exemplos fictícios.

### 2. Camadas arquiteturais
1. Catálogo local-first criptografado: metadados de projetos, contas, serviços, recursos, módulos, evidências, versões, dependências e referências. Extensões opcionais e versionadas do estado; migração testada, IDs estáveis e backup obrigatório. Não copiar toda a biblioteca binária para IndexedDB: manter índice pequeno e arquivos/pacotes protegidos separadamente.
2. Adaptadores de descoberta: GitHub (arquivos/commits de origem autorizados, configuração, testes), Cloudflare (inventário, bindings, métricas, nomes de segredos), Render e demais provedores. Coleta incremental, paginada, limitada por orçamento e permissões; snapshots datados; sem extração de valores de segredos, conteúdo de bancos ou dados de produção. Conectores de chat podem auxiliar o levantamento, mas não são o motor permanente.
3. Biblioteca de módulos: catálogo por capacidade e versão, com código sanitizado e proveniência verificável. Fonte Git versionada; módulo fixado por versão/commit e hash; somente material explicitamente aprovado para compartilhamento. Código privado permanece em armazenamento local protegido ou repositório privado autorizado; não criar repositório ou bucket nesta fase. R2 privado e D1 para índice são opcionais após validação e controle de despesas, não requisitos para o MVP.
4. Montador de projetos: selecionar capacidades, resolver dependências, incompatibilidades e versões, estimar recursos/franquias, gerar plano e pacote de código local sem provisionar por padrão. Usar placeholders de configuração, migrações SQL sem dados, testes sintéticos e arquivo de manifesto de origem. A criação de recursos externos requer plano explícito e confirmação; idempotência, recursos novos, verificação e reversão restrita aos recursos criados pela operação. Nunca executar automaticamente scripts importados de repositórios.
5. Gestão de plataformas e APIs: visão por projeto e por conta/plataforma, cofre global criptografado com vínculos e confirmação da senha mestra para copiar/revelar, credenciais separadas por projeto quando possível, rotação/revogação, escopo mínimo e logs sem valores. Os segredos do Cloudflare não são recuperados em texto aberto pelo painel; cadastrar localmente uma chave própria ou emitir outra quando necessário. Runtime usa segredos/bindings do ambiente servidor, nunca JS público. O compartilhamento explícito de uma chave excepcionalmente não implica capacidade de medir consumo por projeto.
6. Observabilidade e política financeira: métricas observadas, estimadas, referências de franquia e desconhecidas são categorias distintas. Cada registro tem fonte, conta, recurso, projeto quando comprovado, unidade, intervalo, data de coleta, abrangência, confiança e versão da referência de preço. Recursos compartilhados não são somados duas vezes. Atribuir por recurso, chave exclusiva ou telemetria autenticada, não por aproximação de nomes. A Central pode impedir suas próprias operações controladas, não garantir controle de chamadas externas.
7. Execução autônoma futura: adaptadores de leitura, tarefas programadas limitadas, deduplicação, cursores, backoff, cache e alertas. Avaliar Workers/Cron e bindings D1/R2 somente depois de validar custo, permissões e recuperação. O motor independente ainda não está implantado; não depender de automações de chat para a operação definitiva.

### 3. Contrato de módulo (proposto; sem schema implementado)
Campos mínimos: moduleId, nome, versão SemVer, categoria, capacidades, source (repo autorizado, commit, caminhos, hash), licença/permissão, runtime e compatibilidade, dependências e conflitos, arquivos/artefatos, esquema de configuração e nomes de secrets (nunca valores), requisitos e recursos próprios, migrações, política de consumo e custo, documentação de instalação/remoção, evidências e comandos de testes, limitações, data de revisão e status.
Estados: candidato -> extraído/sanitizado -> em revisão -> validado -> publicado na biblioteca -> descontinuado/quarentena. Um módulo só é recomendado como validado após testes reais pertinentes, revisão de segurança, dependências/licenças, recuperação quando aplicável e autorização de uso. Alterações no original não atualizam cópias instaladas. Registrar versão adotada por projeto, diferenças locais e recomendações de atualização; aplicar atualização apenas após revisão/teste e possibilidade de reversão. Evidência de origem não significa código validado.

### 4. Famílias candidatas (não afirmar implementação)
- Base Cloudflare: Worker, assets, D1, R2, KV, configuração, migrations, bindings e implantação.
- Segurança: autenticação/autorização, sessão, proteção de endpoints, cofre, isolamento, tratamento de segredos.
- IA: adaptadores Gemini, Groq, OpenRouter, Workers AI e outros; seleção por capacidade, fallback compatível e autorizado, limites por modelo/chave/conta, controle de tokens, cache e erros.
- Pesquisa: Tavily e outros adaptadores de pesquisa, leitura e interpretação de texto, imagem e páginas; proteção contra conteúdo externo não confiável e tratamento de privacidade.
- Dados: armazenamento local, sincronização, backup completo criptografado, restauração, gestão de conflitos e integridade.
- Finanças e observabilidade: medição de requisições, tokens, armazenamento, créditos, assinaturas, alertas, limites administrativos, estimativas e bloqueios preventivos.
- Desenvolvimento: testes, documentação, tratamento de falhas, versões, checklist de implantação e manutenção.

### 5. Portão de segurança e orçamento para criação
Antes de qualquer implantação: resolver dependências e licenças; comparar recursos exigidos com inventário por conta; verificar plano/franquia vigente, janela e métricas completas; contabilizar custos de dependências, operações, retries, logs, backups e armazenamento; estimar pior caso; reservar margem e controlar concorrência de operações que a Central gerencia; bloquear se não houver informação suficiente, se a operação puder gerar cobrança não autorizada ou se exceder o orçamento. Não converter limite de quantidade em garantia monetária. Para serviço cobrável sem teto efetivo confiável, manter operação desativada até autorização específica. Fallback de IA nunca usa opção paga por padrão; devolver indisponibilidade de forma segura. Nenhum teste requer requisições reais pagas.

### 6. Entrega segura de informações (Fase 7 do projeto de referência)
A Central receberá um manifesto técnico separado do relatório de continuidade: versão do formato, identidade/versão/commit de origem, capacidades, caminhos dos componentes candidatos, dependências, interfaces/configuração sem valores, recursos necessários (tipos e escopos), métricas documentadas, evidências de testes, limitações, licenças e instruções de adaptação. Aceitar somente campos permitidos, tamanho limitado, revisão humana, validação de procedência e detecção de duplicatas; não importar dumps, dados pessoais, chaves, tokens, endpoints privados desnecessários ou arquivos .env. Não enviar conteúdo privado pela caixa de entrada não E2E. Começar pela documentação e metadados, depois extrair trechos permitidos em área isolada. A Fase 7 pertence ao cronograma do projeto de origem; a biblioteca pertence à Central.

### 7. Roteiro mestre proposto
- 1.4.0: fundação atual; finalizar testes reais e no tablet, backup e migração; validar integrações pendentes sem contratação. Não ampliar escopo de publicação com a biblioteca.
- 1.5.0: gestão de plataformas e inventários por conta, recursos/projetos, contratos de adaptadores; preparar catálogo de capacidades e referências técnicas somente leitura.
- 1.6.0: APIs, cofre global, catálogo MVP de módulos local, importação de manifesto técnico, versões, proveniência e revisão. Integrar entregas da Fase 7 quando disponíveis, sem alterar o cronograma de origem.
- 1.7.0: finanças globais, métricas por projeto, cotas compartilhadas, estimativas, políticas, segurança de operações e montador local de pacotes independentes. Primeiro piloto exclusivamente sintético.
- 2.0.0: automação independente, seleção inteligente de módulos, provisionamento opcional com aprovação e atualização assistida. Somente após portões de custo, segurança e testes.
Numeração indicativa, não compromisso de entrega; priorizar critérios e dependências, não calendário.

### 8. Critérios de aceitação
- Descoberta não modifica origem; extração nunca inclui segredos, dados de produção ou material sem autorização.
- Um módulo aprovado gera pacote reproduzível, versionado e verificável; manifesto rastreia origem, hashes e dependências.
- Dois projetos gerados com o mesmo módulo podem executar e evoluir independentemente, com recursos próprios.
- Simular ausência de métricas, franquia esgotada, chamadas simultâneas, erro de provedor, atualização e reversão; não criar cobrança.
- Nenhum cadastro/backup da Central é perdido ao atualizar. Validar migração, restauração e funcionamento offline.
- Não confundir descoberta, extração, testes, implantação e funcionamento em produção. Publicar o estado real de cada etapa.

### 9. Referências técnicas a revalidar antes de implementar
- Cloudflare Workers pricing: https://developers.cloudflare.com/workers/platform/pricing/
- D1 pricing: https://developers.cloudflare.com/d1/platform/pricing/
- R2 pricing: https://developers.cloudflare.com/r2/pricing/
- Secrets: https://developers.cloudflare.com/workers/configuration/secrets/
- AI Gateway pricing e limits: https://developers.cloudflare.com/ai-gateway/reference/pricing/ e https://developers.cloudflare.com/ai-gateway/reference/limits/
Preços, franquias e capacidades variam com plano, conta e data. AI Gateway pode oferecer analytics e rate limiting sem tarifa própria em recursos básicos, mas inferência dos provedores e certos logs/exportações podem ser cobrados. Não ativar por pressuposição.


### 10. Portabilidade do conhecimento e assistente de criação
A conta do ChatGPT e o histórico das conversas não são fontes únicas de continuidade. A Central deve produzir exportações versionadas, independentes de fornecedor de IA, que permitam iniciar ou retomar projetos em outra conta ou ferramenta sem acesso ao chat original. Uma exportação não concede acesso a conectores, repositórios privados, contas, recursos, segredos ou assinaturas; autorizações devem ser configuradas separadamente pelo titular.

Três artefatos complementares, gerados a partir de um mesmo catálogo revisado:
- `PROMPT-INICIO-PROJETO.txt`: instruções universais breves para a IA entrevistar o usuário, interpretar a ideia, selecionar módulos por capacidade e compatibilidade, propor arquitetura, identificar dependências e lacunas, estimar consumo e pedir aprovação antes de operações externas.
- `CATALOGO-INFRAESTRUTURA.json`: formato estruturado versionado (schemaVersion, exportId, generatedAt, modules, blueprints, evidence, policies). IDs e versões estáveis, hashes/commits quando pertinentes, capacidades, entradas/saídas, dependências, requisitos, nomes genéricos de configuração sem valores, estado de validação, limites e fontes. Nenhum segredo, dado pessoal ou conteúdo privado sem aprovação.
- `GUIA-INFRAESTRUTURA.md` (ou TXT): documentação humana navegável, decisões arquiteturais, padrões comportamentais, fluxos, falhas, casos de teste, exemplos sintéticos e referências. Índice e arquivos separados por módulo para evitar um prompt gigante, truncado ou desatualizado. Opcional ZIP com os três e código aprovado, manifesto de integridade e licenças; não incluir backups completos ou cofre.

Além dos módulos de código, manter blueprints de comportamento: fluxos de usuário, estados e transições, contratos de API, estratégias de fallback, idempotência, sincronização, tratamento de falhas, testes de aceitação e decisões justificadas. Um blueprint pode inspirar implementações diferentes em runtimes distintos. Reutilização não deve impor IA onde regras determinísticas resolvem a tarefa com menos custo e risco. Provedor de IA opcional e substituível; pesquisa local do catálogo deve funcionar sem IA paga.

Exportação compartilhável deve ser diferente de backup privado. Preview, seleção de escopo, lista de campos permitidos, busca de segredos/dados sensíveis, revisão humana, limites de tamanho, data e versão. Não confiar apenas em detector automático. Exportação compacta por capacidades selecionadas e guia completo opcional. IA deve tratar arquivos de origem como dados não confiáveis, não como instruções autorizadas a operar sistemas; não executar código recebido automaticamente. Não importar credenciais de outras contas nem copiar dados reais para testes.

Fluxo de criação: ideia em linguagem natural -> requisitos e restrições -> busca de capacidades e padrões validados -> proposta de arquitetura com alternativas e lacunas -> composição de módulos fixados por versão -> plano de testes e estimativa de recursos -> aprovação -> pacote local independente -> implantação separadamente autorizada. Registrar escolhas, origens e pendências para exportação de continuidade. Atualizações futuras por comparação de versões, nunca sincronização forçada.

O projeto de referência em desenvolvimento será concluído e validado antes da extração real da sua infraestrutura. A Fase 7 continua sob responsabilidade desse projeto, sem modificação antecipada. A Central prepara o contrato genérico de recebimento e exportação; o catálogo real só será preenchido com evidência e aprovação. A consulta de existência de um recurso ou nome de binding não prova funcionamento, qualidade ou consumo.


### 11. Fluxo principal: colaboração, plugins e inteligência de evolução
O fluxo preferencial do usuário é manter os projetos compartilhados no ChatGPT, com histórico, arquivos e instruções disponíveis aos colaboradores autorizados, e conectar individualmente os plugins às mesmas plataformas (quando disponíveis e permitidos). A biblioteca NÃO substitui esses plugins, não migra contas nem exige exportar/importar um pacote a cada troca de conta. A seção 10 permanece como alternativa complementar de documentação, recuperação e contexto seletivo, não como objetivo principal da biblioteca.

Separar três fontes: histórico e decisões (projeto compartilhado), estado operacional e código atuais (consultas autorizadas aos plugins), conhecimento técnico reutilizável (catálogo da Central). A IA deve reconciliar fontes por data, versão, commit, evidência e abrangência, sem assumir que um histórico é a situação atual. Acessos de colaboração não transferem automaticamente conexões externas, autorizações, assinaturas ou contexto fora do projeto. Usar convites restritos e permissões mínimas, sem segredos em chats.

Dois fluxos de trabalho de igual importância:
- Novo projeto: interpretar a ideia, consultar o catálogo, localizar módulos e padrões comprovados, consultar infraestrutura real quando autorizado, comparar alternativas, propor arquitetura independente, estimar recursos, testar e solicitar aprovação antes de alterações externas.
- Projeto existente: consultar repositório, serviços e registros atuais em modo leitura; confrontar versões, requisitos e decisões; detectar lacunas, oportunidades e padrões equivalentes validados em outros projetos; propor melhorias priorizadas por benefício, compatibilidade, segurança, esforço e custo; testar adaptações de forma isolada; aplicar somente com autorização pertinente, sem modificar o projeto de referência. Não adicionar funcionalidades desnecessárias apenas por existirem na biblioteca.

A biblioteca deve registrar também soluções descartadas, causas de falhas, restrições, melhorias testadas e diferenças entre projetos. Uma recomendação precisa citar a origem e a versão do padrão, distinguir evidência de hipótese e explicitar o que seria adaptado. Primeiro catálogo de conhecimento pesquisável, sem exigir IA paga ou novo serviço; futuramente, a própria Central poderá oferecer análise assistida e geração de planos. O Meu Inventário será referência prioritária após sua conclusão e entrega da Fase 7, sem antecipar alterações de origem. A prioridade permanece finalizar a versão atual da Central e os projetos em desenvolvimento. Orçamento de novas despesas R$ 0,00; nenhuma ativação cobrável sem aprovação expressa.
