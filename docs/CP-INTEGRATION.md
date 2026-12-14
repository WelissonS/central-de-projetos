# Contrato de integração Central de Projetos — proposta CP-Integration v0.1
Data: 2026-12-14. Especificação preliminar, não SDK implementado nem autorização de alteração dos projetos de origem.

## Finalidade
Cada aplicativo próprio poderá fornecer à Central observações técnicas agregadas, estado da versão, documentação da arquitetura e uso de recursos. Nenhum dado operacional pessoal (produtos, conteúdo de livros/receitas, imagens, textos de prompts), credencial, token, log bruto ou backup integral deve ser incluído. A Central não escreve em pastas, bancos, APIs ou código dos aplicativos de origem.

## Transportes progressivos
1. MVP universal: o próprio aplicativo de origem gera manifesto técnico cp-project.json e snapshots cp-metrics-v1.json em uma subpasta de exportação técnica de sua própria pasta Drive, mediante configuração/autorização do titular. A Central lista e lê somente arquivos aprovados por ID/formato/tamanho; não os modifica. Uma exportação manual local equivalente pode preceder o Drive. Não criar arquivos em projetos existentes a partir da Central.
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
- Dados sintéticos apenas, sem cobrança. Não alterar Meu Inventário ou Libres antecipadamente.
