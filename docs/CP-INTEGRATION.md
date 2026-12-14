# Contrato de integração Central de Projetos — proposta CP-Integration v0.1
Data: 2026-12-14. Especificação preliminar, não SDK implementado nem autorização de alteração dos projetos de origem.

## Finalidade
Cada aplicativo próprio poderá fornecer à Central observações técnicas agregadas, estado da versão, documentação da arquitetura e uso de recursos. Nenhum dado operacional pessoal (produtos, conteúdo de livros/receitas, imagens, textos de prompts), credencial, token, log bruto ou backup integral deve ser incluído. A CENTRAL DE PROJETOS é observadora, não controladora: não escreve em pastas, bancos, APIs, código, configurações, permissões ou recursos de origem. Escrita somente em seu espaço próprio. O produtor funciona sem a CENTRAL DE PROJETOS; a projeção é opcional.

## Transportes progressivos
1. MVP universal: o próprio aplicativo de origem gera manifesto técnico cp-project.json e snapshots cp-metrics-v1.json em uma subpasta de exportação técnica de sua própria pasta Drive, mediante configuração/autorização do titular. A Central lista e lê somente arquivos aprovados por ID/formato/tamanho; não os modifica. Uma exportação manual local equivalente pode preceder o Drive. Não criar arquivos ou pastas em projetos existentes a partir da CENTRAL DE PROJETOS. A subpasta técnica é criada e mantida exclusivamente pelo produtor; no piloto Libris o nome acordado é 07 - Integração com a CENTRAL DE PROJETOS, fora da biblioteca portátil. Confirmar IDs e autorização de leitura da subpasta, sem acesso ao acervo pessoal; a pasta permanece planejada.
2. Android local opcional: ContentProvider de leitura com URI content://<applicationId>.central.integration/v1/snapshot, autoridade e contrato versionados. Permitir apenas projeção agregada e colunas fixas; rejeitar insert/update/delete, chamadas arbitrárias, caminhos externos e parâmetros não reconhecidos. Se os aplicativos forem assinados com certificado compatível, permissão signature; se não, escolher mecanismo de concessão explícita de leitura para arquivo/URI ou autenticação de chamador com pacote e certificado verificados, após revisão. Não mudar a chave de assinatura dos APKs existentes para forçar compatibilidade. Declarar visibilidade restrita de pacotes no consumidor. Não usar root, AccessibilityService, leitura de bancos privados ou QUERY_ALL_PACKAGES como padrão. PWA não tem automaticamente acesso a APIs nativas.
3. Servidor opcional: endpoint autenticado somente leitura de métricas/documentação sanitizada. Implementar apenas quando necessário; não publicar dados nem segredos. Integração por GitHub, Cloudflare, Render e Drive continua independente. Não expor valores de secrets. Cada fonte exige permissões próprias.

## Exemplo fictício de snapshot
```json
{
  "schemaVersion": 1,
  "kind": "cp-metrics",
  "projectId": "example-project",
  "snapshotId": "example-unique-id",
  "app": { "packageId": "com.example.project", "versionName": "1.0.0", "versionCode": 1 },
  "deviceId": "example-installation-id",
  "observedAt": "2026-12-14T20:00:00Z",
  "metrics": [
    {
      "metric": "ai.requests",
      "provider": "example-provider",
      "model": "example-model",
      "accountRef": "example-account-alias",
      "keyRef": "example-key-alias",
      "scope": "project",
      "unit": "requests",
      "aggregation": "interval_total",
      "from": "2026-12-14T00:00:00Z",
      "to": "2026-12-14T20:00:00Z",
      "value": 42,
      "evidence": "observed",
      "coverage": "partial",
      "source": "app-meter"
    },
    {
      "metric": "android.storage.data",
      "scope": "device",
      "unit": "bytes",
      "aggregation": "gauge",
      "value": null,
      "evidence": "unknown",
      "source": "android-storage"
    }
  ]
}
```
Todos os números são fictícios. Definir schema formal e testes antes de produção. metric/provider/model/scope/unit/aggregation/evidence/coverage têm enum ou allowlist versionada. Identidades e aliases sem segredos; nenhuma chave literal ou hash de token. Horários UTC e janelas reais do provedor, fuso de reset separado. Separar app, dados e cache (cache pode ser subconjunto dos dados); volume e dispositivo. Contadores podem incluir chamadas, tokens entrada/saída, créditos, custos quando informados pelo fornecedor, retries, falhas, leituras/escritas D1, bytes, tamanho/cache local. Custos com moeda e fonte. Zero somente observado. Diferenciar observado, estimado, referência e desconhecido; distinguir total cumulativo, delta e gauge. Evitar somar intervalos sobrepostos, dispositivos e conta sem deduplicação. Não somar métricas globais a métricas de projeto. Permitir revogação e desativação. Validar origem, conta, versão, tamanho, tipos, datas, IDs e duplicidade. Arquivo produzido por app não é prova automática de exatidão; tratar como dados não confiáveis.

## Manifesto técnico cp-project.json (campos propostos)
schemaVersion, projectId estável, nome, packageId, versão, repositório/commit, referências de arquivos e recursos aprovadas, capacidades, formatos, arquiteturas, dependências, nomes genéricos de configurações, tipos de métricas, evidências de testes, restrições e interfaces de exportação. Nenhuma cópia de credencial, dados pessoais ou código privado não aprovado. Revisão do projeto de origem antes de disponibilizar.

## Controle financeiro
Monitoramento retrospectivo não impede cobranças. Implementar medição e prevenção antes da chamada no projeto de origem; orçamento R$ 0,00 de novas despesas. Chaves separadas por projeto quando possível, limites reais por provedor/modelo/conta e janelas, reserva de uso, reconciliação com resposta/usage e falhas, política de fallback somente gratuito autorizado. Para franquia compartilhada entre dispositivos/apps, usar portão servidor com reserva atômica ou limites rígidos do provedor, ou alocações comprovadamente conservadoras cuja soma não exceda a franquia. Drive é sincronização eventual, não contador atômico de consumo. Sem métrica suficiente, sem caminho seguro ou sem orçamento, bloquear chamadas potencialmente pagas; nunca liberar por padrão. Não ativar serviços pagos, enviar prompts privados ou realizar chamadas de teste pagas.

## Testes de aceitação
- Fonte intacta e ausência de escrita, exclusão, alteração de permissões ou fuga da pasta autorizada.
- Snapshot válido/duplicado/inválido/futuro/desatualizado, campos extras/segredos, limite de tamanho, versão desconhecida, acesso revogado.
- Dois dispositivos, sem rede, conflitos, cache e reautorização; sem contagem duplicada.
- Permissão Android negada, app não instalado, certificados diferentes, chamador não autorizado, método de escrita proibido.
- Quota esgotada, métricas ausentes, chamadas simultâneas, provedor indisponível e fallback.
- Dados sintéticos apenas, sem cobrança. Não alterar Meu Inventário, Libris ou qualquer origem pela CENTRAL DE PROJETOS.

## Alinhamento de compatibilidade e evidência — 14/12/2026
Adendo de planejamento ao v0.1, sem mudança de schema ou novos campos obrigatórios. Confirmar projectId estável independentemente de packageId, nome e versão em registro privado. cp-project.json e cp-metrics-v1.json são o MVP; changelog.json, capabilities.json e Histórico/ são opcionais futuros, sujeitos a acordo versionado. O manifesto pode apontar para documentos existentes. Não presumir que a projeção exista. Registrar commit/versão do APK quando disponível, não substituí-los pelo HEAD; proposta de campo adicional deve ser alinhada antes de formalizar v1. Separar planejado, código identificado, configurado, compilado/testado (escopo), publicado e funcionamento real. GitHub incremental por commit, Drive incremental por ID/revisão, site publicado para informações oficiais, APK para execução. Divergências sinalizadas para revisão, sem modificar origem. Revogação impede novas consultas; retenção/remoção de cópias próprias é decisão explícita. Backups de conhecimento, código autorizado e recuperação são distintos de links; testar integridade e restauração própria. Sem SDK obrigatório, sem servidor contínuo, sem IA obrigatória para JSON. Controle de custos independente de cada produtor; Central observa e emite alertas, não controla outros apps. Testar fonte intacta, falha da Central/desinstalação sem bloquear produtor, atalhos/escape, troca de conta, revogação, snapshots duplicados ou conflitantes e ausência de projeção.

## Protótipo de consumidor local
Leitor de snapshots sintéticos em integration/cp-snapshot.mjs; subconjunto e limites provisórios, sem alteração do contrato, manifesto ou integração ativa. Ver [CP-LEITOR-EXPERIMENTAL.md](CP-LEITOR-EXPERIMENTAL.md). Testes de validação e prévia no CI experimental.
