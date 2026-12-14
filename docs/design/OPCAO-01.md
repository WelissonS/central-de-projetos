# Opção visual 01 — Painel administrativo escuro
Status: opção aprovada pelo titular para referência futura (não layout definitivo, não alteração da interface atual). Registro de 14/12/2026.

## Identidade e organização
- Cabeçalho CENTRAL DE PROJETOS, menu, perfil Google e identificação de versão em local discreto.
- Tema escuro: fundo #101b23, superfícies #233740, destaque #91dfc4, texto claro, hierarquia compacta e legibilidade. Cores exatas são referência, sujeitas a teste de contraste.
- Painel inicial: quatro cartões — Projetos cadastrados, Serviços monitorados, Armazenamento online, Novas despesas autorizadas. Contagens/medidas desconhecidas usam travessão, nunca zero fictício; R$ 0,00 corresponde ao orçamento autorizado, não ao custo observado.
- Atalhos em grade: Projetos, Contas, Google Drive, GitHub, Cloudflare, Render, Inteligências artificiais, Credenciais, Consumo, Biblioteca, Meu perfil, Novo projeto.
- Navegação principal: **Início | Projetos | Consumo | Biblioteca | Ajustes**. Celular: barra inferior, com rótulos e alvos de toque. Tablet: menu lateral adaptável, painel maior, grade e detalhes lado a lado quando houver espaço.
- Dentro de Projetos: fichas, arquitetura, versões, evidência, fontes, arquivos técnicos, histórico, credenciais vinculadas por alias; não escrever em projetos acompanhados. Consumo: separar conta, projeto, dispositivo, intervalo, unidade, medição, estimativa e referência; alertas não são bloqueios externos. Biblioteca: módulos, decisões, experiências, testes, perfil e modelos de início. Ajustes: login, Drive, contas, segurança, sincronização, backup/recuperação, permissões, atualização.
- Cofre isolado, segredos ocultos, reautenticação para revelar/copiar. Sem dados pessoais em protótipos. Carregamento, offline, permissão negada, erro, dado ausente/desatualizado e confirmação de ações destrutivas próprios da Central.
- Manter tema e padrão visual atuais durante migração. Primeiro compatibilidade e recuperação, depois navegação e visual funcional. Não substituir IDs, contratos, armazenamento ou lógica por motivo estético sem testes.

## Entregável de referência
`opcao-01.html` nesta pasta é uma maquete estática responsiva; não é aplicação, não contém navegação funcional, dados reais, autenticação, scripts, integrações ou persistência. Não incluir na exportação do shell de produção. Validar em celular/tablet e com o titular antes da implementação.

## Tela Atualizações
Em Ajustes > Atualizações: status da consulta, versão instalada/disponível, data, tamanho, novidades, baixar com progresso/cancelar/repetir, verificação e instalar; exibir confirmação do sistema quando necessária. Aviso discreto no início. Estados offline, sem novidade, incompatível, download/validação falhos e instalação concluída; retorno automático quando permitido, fallback Abrir. Não bloquear uso normal nem contornar autorização do Android. Ver ../ATUALIZADOR-ANDROID.md. Protótipo visual, não implementação da tela.
