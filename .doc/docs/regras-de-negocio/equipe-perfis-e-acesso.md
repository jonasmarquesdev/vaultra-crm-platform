---
title: Equipe, perfis e acesso
sidebar_position: 9
description: Cadastro, saída e exclusão de empresa, login e sessão, troca de empresa, perfis de acesso e o que cada um pode fazer, gestão da equipe e isolamento entre empresas.
---

# Equipe, perfis e acesso

Esta página reúne como uma empresa entra no Vaultra, como as pessoas acessam o CRM, o que cada perfil vê e faz, e como o administrador gerencia a equipe.

## Cadastro da empresa

- O cadastro é público, na tela de criar conta. Ele pede o nome da empresa, o nome da pessoa, e-mail, senha e uma sugestão inicial para o catálogo de serviços.
- Quem cadastra a empresa vira o primeiro usuário, com o perfil Administrador (`ADMIN_EMPRESA`).
- Junto com a empresa, o CRM cria:
  - a assinatura em Aguardando ativação (`INCOMPLETE`), com 3 assentos (valor padrão; ver [Assinatura e cobrança](./assinatura-e-cobranca.md));
  - o fuso horário `America/Sao_Paulo` (valor padrão), usado, por exemplo, no filtro de follow-ups de hoje;
  - o funil padrão, com cinco etapas (ver [Funil e oportunidades](./funil-e-oportunidades.md));
  - o catálogo inicial de serviços, com os itens ajustados na tela ou os da sugestão escolhida (ver [Catálogo de serviços](./catalogo-de-servicos.md)).
- Se o e-mail já tem conta, há dois casos. A comparação ignora maiúsculas e minúsculas:
  - quem não está ativo em nenhuma empresa (saiu, foi desativado ou a empresa foi excluída) cadastra a nova com o mesmo e-mail e a senha que já usava. O nome digitado é ignorado: vale o da conta;
  - nos outros casos, inclusive com a senha errada, o cadastro é recusado: "Já existe uma conta com este e-mail. Se você é administrador, entre e use "Criar empresa" no menu da empresa. Se não participa mais de nenhuma empresa, cadastre com a senha que já usava." O texto é sempre o mesmo, para não revelar a situação da conta.
- Validações: nome da empresa com até 160 caracteres, nome da pessoa com até 120, e-mail válido com até 254 e senha de 8 a 72 caracteres.
- Logo após o cadastro, a pessoa já está logada e vai para a tela Assinatura, com o aviso "Empresa criada! Ative a assinatura para liberar o CRM para a equipe."

## Dados da empresa

- Em Configurações › Empresa, o Administrador informa a cidade e o estado da empresa.
- A cidade aparece sob o nome da empresa, no cartão do topo da barra lateral, para toda a equipe, no formato "São Paulo, SP". Para os outros membros, a mudança aparece quando a tela é recarregada.
- Os dois campos são opcionais, mas andam juntos: não dá para salvar só a cidade ou só o estado. Deixar os dois vazios apaga a informação.
- A cidade é texto livre, com até 80 caracteres. Ela não muda o fuso horário da empresa.
- O cadastro da empresa não pede a cidade. Uma empresa sem cidade mostra só o nome.

## Login

- O login pede só e-mail e senha. O e-mail é único na plataforma: cada pessoa tem uma conta só, com a mesma senha em todas as empresas de que participa.
- Quem participa de uma empresa entra direto nela. Quem participa de várias entra na última que usou e troca pelo seletor (ver Várias empresas).
- O e-mail não diferencia maiúsculas de minúsculas.
- E-mail inexistente, senha errada e usuário desativado em todas as empresas recebem a mesma resposta: "E-mail ou senha inválidos". Quem foi desativado em uma empresa e segue ativo em outra entra na outra.
- O login funciona mesmo com a assinatura bloqueada. Nesse caso, a pessoa só consegue usar a tela Assinatura e, se for Administrador, Configurações › Empresa.
- Numa empresa excluída, só os administradores dela entram. Quem também participa de outra em uso entra nessa outra (ver Excluir a empresa).
- Cada login com senha e cada troca de empresa atualizam o Último acesso mostrado na tela Equipe. Ele é contado por empresa: entrar em uma não muda o da outra. A renovação automática da sessão não atualiza esse campo.
- Depois do login, a pessoa volta para a página que tentava abrir. Sem página de destino, vai para o Dashboard.

## Várias empresas

- Uma pessoa pode participar de várias empresas com a mesma conta. Em cada uma ela tem um perfil próprio: pode ser Administrador em uma e Vendedor em outra.
- O CRM mostra sempre uma empresa por vez, a empresa ativa. Nome, iniciais e cidade dela ficam no cartão do topo da barra lateral, logo abaixo do logo. Com a barra recolhida, aparecem só as iniciais.
- O cartão é o seletor: ele abre a lista "Suas empresas", em ordem alfabética, com o perfil e a cidade de cada uma e a atual marcada. Para o Administrador, o fim da lista tem a opção Criar empresa. Para quem não é Administrador e participa de uma empresa só, o cartão não abre nada.
- A lista traz só as empresas em que a pessoa está ativa, e serve a todos os perfis.
- As empresas excluídas que ainda dá para restaurar ficam no grupo Excluídas, no fim da lista, com a data em que serão apagadas. Só os administradores delas as veem.
- Trocar de empresa não pede senha. A tela recarrega no Dashboard da empresa escolhida, com o perfil que a pessoa tem nela. Menu, dados, contadores e notificações passam a ser os dessa empresa.
- A empresa ativa vale para o navegador inteiro. As outras abas abertas no CRM recarregam sozinhas e também mudam de empresa. Outros navegadores e aparelhos continuam na empresa em que estavam.
- Dá para trocar para uma empresa com a assinatura bloqueada. Valem nela as mesmas telas do login com a assinatura bloqueada.
- Se a pessoa foi desativada na empresa escolhida depois de abrir a lista, a troca é recusada com "Você não tem acesso a esta empresa" e ela continua onde estava.
- Há dois jeitos de participar de mais uma empresa: criar uma ou ser incluído na equipe por um administrador dela (ver Gestão da equipe).

### Criar outra empresa

- Só o Administrador cria outra empresa. Vale o perfil na empresa ativa: quem é Administrador em uma e Vendedor em outra só vê a opção Criar empresa enquanto está na primeira. A opção funciona também com a assinatura da empresa atual bloqueada.
- O formulário pede só o nome da empresa e a área de atuação, com a sugestão inicial do catálogo, como no cadastro. Nome, e-mail e senha são os da conta.
- Cada administrador pode ter só uma empresa em Aguardando ativação. A segunda é recusada com "Você já tem uma empresa aguardando ativação. Ative a assinatura dela antes de criar outra."
  - Contam as empresas em que a pessoa é administradora. As canceladas e as excluídas não contam.
  - Não há limite para empresas com a assinatura ativada.
  - O limite não vale com o bloqueio por assinatura desligado, como no ambiente local.
- A empresa nasce igual à do cadastro público: assinatura em Aguardando ativação, 3 assentos, funil padrão e catálogo inicial. Quem a cria é o Administrador dela.
- A pessoa já sai dentro da empresa nova, na tela Assinatura, com o aviso "Empresa criada! Ative a assinatura para liberar o CRM para a equipe."
- Nada muda nas outras empresas: perfil, dados, equipe e assinatura de cada uma continuam separados. A equipe da empresa atual não é avisada.

### Sair de uma empresa

- Qualquer perfil sai da empresa ativa pela opção "Sair desta empresa", no menu do usuário, com confirmação. Funciona também com a assinatura bloqueada.
- Sair tem o mesmo efeito de ser desativado pelo administrador: o assento é liberado, e os leads, oportunidades e follow-ups continuam no nome de quem saiu, para o administrador reatribuir.
- O único administrador ativo não pode sair: "Você é o único administrador desta empresa. Antes de sair, torne outra pessoa administradora na tela Equipe." Quem está sozinho na empresa pode excluí-la.
- Depois de sair, a pessoa continua conectada na última empresa que usou entre as outras. Se não participa de nenhuma, volta para o login, que passa a recusá-la. Para voltar a usar o CRM, ela cadastra uma empresa com a mesma conta (ver Cadastro da empresa).
- Para voltar à empresa, depende de um administrador dela, que a reativa na tela Equipe.
- Os administradores da empresa recebem um aviso no sino, para reatribuir os registros (ver [Notificações](./notificacoes.md)). Na tela Equipe, a pessoa aparece como inativa.

### Excluir a empresa

- Qualquer Administrador exclui a empresa, em Configurações › Empresa. Para confirmar, ele digita o nome dela. Maiúsculas e minúsculas não fazem diferença.
- A assinatura precisa estar em Aguardando ativação ou Cancelada. Com ela Ativa ou em Pagamento pendente, a tela pede para cancelar antes (ver [Assinatura e cobrança](./assinatura-e-cobranca.md)).
- Ao excluir:
  - os outros perfis perdem o acesso em até 15 minutos, na próxima renovação da sessão, e a empresa some da lista deles;
  - os administradores que entram nela veem só a tela "foi excluída", com a data em que os dados serão apagados e as opções de restaurar, ir para outra empresa, criar uma ou sair;
  - o número de WhatsApp é liberado na hora, e outra empresa pode usá-lo. As conversas ficam guardadas até os dados serem apagados.
- Durante 30 dias, qualquer administrador dela pode restaurar a empresa. A equipe e os dados voltam como estavam, menos o WhatsApp, que precisa ser configurado de novo.
- Depois dos 30 dias, os dados são apagados de vez: leads, oportunidades, follow-ups, conversas, histórico, catálogo, funil, notificações e equipe. Isso acontece de madrugada e não pode ser desfeito.
- As contas das pessoas não são apagadas. Quem participa de outras empresas continua nelas, e quem não participa pode cadastrar uma nova com o mesmo e-mail e senha.

## Sessão

- A sessão tem duas credenciais: a de acesso, válida por 15 minutos, e a de renovação, válida por 30 dias.
- Quando o acesso vence, o CRM renova a sessão sozinho, sem pedir login.
- Cada renovação troca a credencial de renovação por uma nova e reinicia a contagem de 30 dias. Quem usa o CRM pelo menos uma vez a cada 30 dias continua conectado. Depois de 30 dias sem uso, é preciso entrar de novo.
- Cada credencial de renovação só pode ser usada uma vez:
  - se uma credencial já trocada for apresentada de novo até 30 segundos depois da troca, ela só é recusada (isso acontece com requisições simultâneas do mesmo navegador);
  - depois desses 30 segundos, o CRM trata o caso como possível vazamento e encerra todas as sessões do usuário, em todos os dispositivos e em todas as empresas.
- Cada sessão pertence a uma empresa. A renovação mantém a empresa, e a troca, a criação e a saída de uma empresa encerram a sessão atual e abrem outra na empresa de destino.
- "Sair" fica no menu do usuário, que abre pelo avatar no canto superior direito ou pelo nome no rodapé da barra lateral. Não confundir com "Sair desta empresa", logo acima (ver Sair de uma empresa). Sair encerra só a sessão daquele navegador. Os outros dispositivos continuam conectados.
- Quando a sessão acaba, a pessoa volta para a tela de login.
- As credenciais ficam em cookies que o código da página não consegue ler (ver [arquitetura](../tecnico/arquitetura.md), seções 1 e 3).
- Nota para devs: as durações vêm de `JWT_ACCESS_TOKEN_TTL` (padrão 15 min) e `JWT_REFRESH_TOKEN_TTL` (padrão 30 dias).

## Perfis

| Perfil | Valor | Papel |
|---|---|---|
| Administrador | `ADMIN_EMPRESA` | Vê todos os dados da empresa, gerencia equipe, assinatura, WhatsApp e catálogo, e atribui registros a qualquer membro. |
| Vendedor | `VENDEDOR` | Trabalha os próprios leads, oportunidades e follow-ups. |
| Atendente | `ATENDENTE` | Atende as conversas do WhatsApp e trabalha os próprios leads e follow-ups. |

- Hoje Vendedor e Atendente têm exatamente as mesmas permissões. A diferença é só o nome (ver A confirmar).
- O perfil define o acesso. O cargo, como "Gestora comercial", é só informativo (ver Gestão da equipe).
- O perfil é da pessoa naquela empresa, e não da conta. Mudar o perfil em uma empresa não altera o das outras.
- Uma empresa pode ter mais de um Administrador.
- O menu do Vendedor e do Atendente não mostra Equipe nem os itens de Configurações (Empresa, Assinatura, WhatsApp e Serviços).
- Se Vendedor ou Atendente abrirem Equipe, Configurações › Empresa, Configurações › WhatsApp ou Configurações › Serviços pelo endereço, a tela mostra "Acesso restrito" com o texto "Esta área é exclusiva do administrador da empresa."
- A tela Assinatura é a exceção: todos os perfis podem abri-la para ver a situação, mas só o Administrador altera.

## Quem pode fazer o quê

Matriz por módulo. Nas linhas abaixo, "enxerga" quer dizer o que o perfil consegue ver naquele módulo, conforme a linha Ver.

| Módulo | Ação | Administrador | Vendedor e Atendente |
|---|---|---|---|
| [Dashboard](./dashboard.md) | Ver indicadores | Da empresa inteira, com desempenho por membro | Só os próprios números |
| [Leads](./leads.md) | Ver | Todos | Os próprios e os sem responsável |
| Leads | Criar | Sim; o responsável padrão é quem cria | Sim; sempre como responsável |
| Leads | Editar e excluir | Todos | Os que enxerga |
| Leads | Definir o responsável | Qualquer membro ativo | Só a si mesmo, respondendo primeiro à conversa |
| [Funil e oportunidades](./funil-e-oportunidades.md) | Ver oportunidades | Todas, com filtro por responsável | Só aquelas em que é o responsável |
| Funil e oportunidades | Criar, editar, mover de etapa e excluir | Todas | As próprias, em leads que enxerga |
| Funil e oportunidades | Definir o responsável | Qualquer membro ativo | Só a si mesmo |
| Funil e oportunidades | Etapas do funil | Só ver | Só ver |
| [Follow-ups](./follow-ups.md) | Ver | Todos, com filtro por responsável | Só os atribuídos a si |
| Follow-ups | Criar, editar, concluir, reabrir e excluir | Todos | Só os atribuídos a si |
| Follow-ups | Atribuir a outro membro | Qualquer membro ativo | Não |
| [Clientes e pós-venda](./clientes-e-pos-venda.md) | Ver clientes | Todos | Os próprios e os sem responsável |
| Clientes e pós-venda | Ver tarefas de acompanhamento | Todas | Só as atribuídas a si |
| Histórico do lead | Ver e registrar interações | Em qualquer lead | Nos leads que enxerga |
| Histórico do lead | Excluir interação | Qualquer uma | Só as que registrou |
| [Catálogo de serviços](./catalogo-de-servicos.md) | Ver itens ativos e inativos | Sim | Sim |
| Catálogo de serviços | Criar, editar, ativar, desativar e reordenar | Sim | Não |
| [Atendimento](./atendimento-whatsapp.md) | Ver todas as conversas, responder e abrir | Sim | Sim |
| Atendimento | Encerrar e reabrir qualquer conversa | Sim | Sim |
| Atendimento | Iniciar conversa a partir de um lead | Qualquer lead | Leads que enxerga |
| Atendimento | Trocar o responsável pela conversa e pelo lead | Qualquer membro ativo | Não; assume ao responder primeiro |
| Configurações › Empresa | Alterar a cidade e o estado | Sim | Não; vê a cidade na barra lateral |
| Configurações › Empresa | Excluir e restaurar a empresa | Sim, sem assinatura em vigor | Não |
| Configurações › WhatsApp | Ver e alterar o número | Sim | Não |
| Seletor de empresa | Trocar entre as empresas de que participa | Sim | Sim |
| Seletor de empresa | Criar outra empresa | Sim, com no máximo uma aguardando ativação | Não |
| Menu do usuário | Sair da empresa | Sim, se não for o único administrador ativo | Sim |
| Equipe | Ver membros, criar, mudar perfil e cargo, ativar e desativar | Sim | Não |
| Equipe | Escolher responsável (membros ativos) e filtrar por responsável (também quem saiu) | Sim | Não aparece nas telas; a lista de nomes dos membros ativos fica disponível só pela API |
| [Assinatura](./assinatura-e-cobranca.md) | Ver situação e assentos em uso | Sim | Sim |
| Assinatura | Assinar e abrir o portal de pagamento | Sim | Não |
| [Busca global](./busca-global.md) | Encontrar leads, conversas e negócios | Da empresa inteira | O que enxerga em cada módulo |
| [Notificações](./notificacoes.md) | Ver e marcar como lidas | Só as próprias; recebe também as de gestão e as de registros sem responsável | Só as próprias |

## Gestão da equipe

- Só o Administrador gerencia a equipe, na tela Equipe.
- A lista mostra todos os membros, ativos e inativos, em ordem alfabética, com e-mail, cargo, perfil, Último acesso ("Nunca acessou" se a pessoa ainda não entrou) e a chave Ativo. A linha do próprio administrador tem a marca "Você".
- Criar membro (botão Novo membro):
  - campos: nome (até 120 caracteres), e-mail, senha inicial (8 a 72 caracteres), perfil, com Vendedor já selecionado, e cargo, opcional;
  - o e-mail é guardado em minúsculas;
  - o administrador define a senha inicial e a repassa ao novo membro "por um canal seguro". O CRM não envia convite nem e-mail;
  - se o e-mail já tem conta no Vaultra, por estar em outra empresa, a pessoa entra na equipe com a conta que já tem: o nome e a senha digitados são ignorados. O aviso na tela diz que ela "entra com a senha que já usa", sem dizer de qual empresa a conta vem;
  - se a pessoa já está nesta equipe, ativa ou não, a inclusão é recusada: "Esta pessoa já está na equipe. Se estiver inativa, reative-a na lista.";
  - o membro já nasce ativo e ocupa um assento. Sem assento livre, a criação é recusada (ver Assentos).
- Na tela, o administrador muda o perfil e liga ou desliga Ativo de cada membro. Qualquer perfil pode virar qualquer outro, inclusive Administrador.
- Cargo:
  - é um texto livre e opcional, com até 60 caracteres. Não muda o que a pessoa pode ver ou fazer;
  - só o Administrador define e altera, inclusive o próprio, pelo lápis ao lado do cargo na lista. Salvar vazio remove o cargo;
  - aparece no rodapé da barra lateral de cada pessoa, sob o nome dela. Sem cargo, o rodapé mostra o perfil;
  - aparece também na tabela Desempenho da equipe do [Dashboard](./dashboard.md#desempenho-por-membro), com a mesma regra;
  - vale por empresa: quem participa de várias pode ter um cargo em cada uma;
  - para os outros membros, a mudança aparece quando a tela é recarregada.
- O administrador não pode alterar o próprio perfil ("Você não pode alterar o próprio perfil") nem desativar a própria conta ("Você não pode desativar a própria conta"). Na tela, esses controles ficam desabilitados na linha "Você".
- Como nenhum administrador consegue rebaixar ou desativar a si mesmo, e o único não consegue sair, a empresa mantém pelo menos um administrador ativo. Há uma exceção, descrita em Limitações atuais.
- Um membro também pode sair sozinho (ver Sair de uma empresa). Na lista, ele aparece como inativo, igual a quem foi desativado.
- Desativar um membro vale só para esta empresa. O acesso dele às outras não muda. A desativação:
  - impede novos acessos a esta empresa e encerra a sessão dele nela na próxima renovação (ver Quando as mudanças passam a valer);
  - libera o assento na hora;
  - não apaga nem redistribui os leads, conversas, oportunidades e follow-ups dele. Eles continuam com ele como responsável e ficam visíveis para o administrador, que pode reatribuí-los;
  - tira o membro das listas de responsável. Ele não pode ser escolhido como responsável de novos registros.
- Reativar um membro exige assento livre.
- Não existe exclusão de usuário, só desativação. Excluir a empresa apaga a equipe, mas não as contas das pessoas.

## Assentos

- Cada membro ativo ocupa um assento, inclusive os administradores. Membros desativados não contam.
- Quem participa de várias empresas ocupa um assento em cada uma em que está ativo.
- O limite é conferido ao criar um membro e ao reativar um membro. Mudar o perfil não consome assento.
- Sem assento livre, a ação é recusada com "Limite de N usuários do plano atingido. Aumente os assentos na assinatura."
- O topo da tela Equipe mostra "X de Y assentos em uso". Com todos os assentos ocupados, o botão Novo membro fica desabilitado e aparece o aviso "Todos os assentos estão em uso. Aumente a quantidade em Configurações › Assinatura."
- Como contratar mais assentos: [Assinatura e cobrança](./assinatura-e-cobranca.md).

## Quando as mudanças passam a valer

- O perfil fica gravado na credencial de acesso, que dura até 15 minutos.
- Mudança de perfil e desativação passam a valer na próxima renovação da sessão, ou seja, em até 15 minutos. Até lá, a pessoa continua com as permissões anteriores.
- Na renovação, o membro desativado tem a sessão encerrada e volta para o login. O acesso é recusado se ele não estiver ativo em outra empresa; se estiver, ele entra nela.
- A tela Equipe mostra a mudança na hora.
- Uma conexão de tempo real que já estava aberta continua recebendo os avisos da empresa até ser encerrada, o que pode levar até 30 minutos.

## Isolamento entre empresas

- Cada empresa só vê os próprios dados. Listas, buscas, indicadores e a caixa de atendimento nunca incluem dados de outra empresa.
- Isso vale também para quem participa de várias: com uma empresa ativa, nada das outras aparece, nem nas notificações nem nos avisos em tempo real. Só a lista "Suas empresas" mostra as outras, e só para a própria pessoa.
- Abrir, alterar ou excluir um registro de outra empresa pelo identificador responde "não encontrado", igual a um registro que não existe. O usuário não consegue saber se o registro existe em outra empresa.
- O mesmo vale ao vincular registros: usar um lead, uma oportunidade, uma etapa do funil ou um membro de outra empresa responde "não encontrado".
- Um administrador não consegue gerenciar usuários de outra empresa. Se um membro participa de outra, o administrador não vê isso em nenhuma tela, a não ser no aviso ao incluir quem já tem conta.
- Dentro da empresa, um registro fora da visibilidade do perfil também responde "não encontrado". Exemplo: o lead de um colega, para um Vendedor.
- Ações de administrador tentadas por outro perfil são recusadas como acesso negado.
- Atribuir um registro a outro membro sem ser administrador é recusado. Exemplo: "Apenas o administrador pode atribuir leads a outros usuários". Oportunidades e follow-ups têm mensagens equivalentes.
- Só dois dados são únicos na plataforma inteira e podem gerar conflito com outra empresa: o e-mail de login e o número de WhatsApp. A mensagem de conflito diz que o dado já está em uso, sem identificar a empresa.
- O banco de dados também isola as empresas, como segunda camada de proteção (ver [arquitetura](../tecnico/arquitetura.md), seção 2).

## Limitações atuais

- Não há recuperação nem troca de senha. A senha inicial é definida pelo administrador e não pode ser alterada depois. Quem a esqueceu também não consegue cadastrar outra empresa com o mesmo e-mail.
- Não há convite por e-mail.
- Não existe forma de renomear uma pessoa nem de trocar o e-mail de login ([pendências](../pendencias.md), item 4).
- Não é possível excluir um usuário, só desativá-lo.
- Desativar um membro não redistribui os registros dele. O administrador precisa reatribuí-los um a um.
- Mudança de perfil e desativação levam até 15 minutos para valer. Nesse intervalo, um administrador rebaixado ainda consegue executar ações de administrador, inclusive mudar o perfil de outros administradores. Se ele rebaixar quem o rebaixou, a empresa fica sem administrador.
- Quem só é Vendedor ou Atendente não consegue criar a própria empresa com o mesmo e-mail enquanto estiver ativo em alguma: a opção não aparece para ele, e o cadastro público recusa o e-mail.
- Quem não participa de nenhuma empresa recebe no login a mesma resposta de senha errada, sem saber que o acesso foi desativado.
- Incluir na equipe quem já tem conta vale na hora, sem a pessoa aceitar antes. Ela pode sair depois.
- Não é possível exportar os dados da empresa antes de excluí-la.
- Não há limite de tentativas de login.
- Não há opção para o usuário encerrar as sessões em todos os dispositivos.
- Não é possível alterar o nome da empresa nem o fuso horário depois do cadastro.
- Vendedor e Atendente têm as mesmas permissões.

## A confirmar

- **Atendente x Vendedor.** A descrição dos perfis no código sugere que o Atendente cuida das conversas e dos próprios leads e follow-ups, sem mencionar oportunidades. Hoje ele tem exatamente as mesmas permissões do Vendedor, inclusive no funil. Definir se os perfis devem ser diferentes.
- **Desativação imediata.** Desativar não encerra as sessões na hora: elas só falham na próxima renovação. Se o membro for reativado antes de o navegador dele tentar renovar, a sessão anterior volta a funcionar sem novo login. Definir se a desativação deve encerrar as sessões imediatamente.
- **Administrador rebaixado.** Definir se a mudança de perfil de um administrador deve valer na hora, para evitar o caso de empresa sem administrador descrito em Limitações atuais.
- **Renomear membro e trocar e-mail.** Já registrado em [pendências](../pendencias.md), item 4.

## Onde está no código

- [AuthService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthService.java) e [AuthDtos](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/AuthDtos.java): cadastro da empresa, login, renovação e saída.
- [TenantSwitchService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/auth/TenantSwitchService.java) (`POST /api/auth/switch-tenant`, `POST /api/auth/create-tenant` e `POST /api/auth/leave-team`), [tenant-switcher.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/tenant-switcher.tsx), [create-tenant-dialog.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/auth/components/create-tenant-dialog.tsx), [leave-team-dialog.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/auth/components/leave-team-dialog.tsx) e [session-sync.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/auth/session-sync.ts): troca, criação e saída de empresa, seletor e aviso às outras abas.
- [TenantDeletionService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/TenantDeletionService.java) e [TenantDeletionController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/TenantDeletionController.java) (`POST` e `DELETE /api/settings/company/deletion`), [company-deletion-card.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/settings/components/company-deletion-card.tsx) e [deleted-tenant-screen.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/deleted-tenant-screen.tsx): exclusão, restauração e limpeza diária. O prazo é `Tenant.RETENTION`.
- [Membership](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/Membership.java) e [AccountDirectory](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/AccountDirectory.java): vínculo da pessoa com a empresa (perfil, cargo e situação) e consultas que passam de uma empresa.
- [TeamService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamService.java), [TeamController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamController.java) e [TeamDtos](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamDtos.java): gestão da equipe e assentos.
- [CompanySettingsController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/CompanySettingsController.java) (`PUT /api/settings/company`) e [company-settings-form.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/settings/components/company-settings-form.tsx): cidade e estado da empresa.
- [Role](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/Role.java): perfis.
- [SecurityConfig](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/security/SecurityConfig.java) e [JwtService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/security/JwtService.java): rotas públicas, perfil na credencial de acesso.
- Visibilidade por perfil: [LeadService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/lead/LeadService.java), [DealService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/deal/DealService.java), [FollowUpService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/followup/FollowUpService.java), [CustomerService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/customer/CustomerService.java), [InteractionService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/interaction/InteractionService.java) e [CatalogController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/catalog/CatalogController.java).
- Telas: [features/team](https://github.com/jonasmarquesdev/vaultra-crm-platform/tree/development/frontend/src/features/team), [navigation.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/navigation.ts) (menu por perfil) e [backend.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/lib/server/backend.ts) (cookies e renovação da sessão).
- Testes: [AuthIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AuthIT.java), [AccessControlIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/AccessControlIT.java), [MembershipIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/MembershipIT.java) (pessoa em várias empresas, limite e saída), [TenantDeletionIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/TenantDeletionIT.java) (exclusão de empresa) e [CompanySettingsIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/CompanySettingsIT.java).
- Códigos de erro (para devs): `EMAIL_IN_USE`, `INVALID_CREDENTIALS`, `INVALID_REFRESH_TOKEN`, `TENANT_UNAVAILABLE`, `PENDING_TENANT`, `LAST_ADMIN`, `COMPANY_NAME_MISMATCH`, `SUBSCRIPTION_ACTIVE`, `FORBIDDEN`, `ALREADY_MEMBER`, `CANNOT_CHANGE_OWN_ROLE`, `CANNOT_DEACTIVATE_SELF`, `SEAT_LIMIT_REACHED`, `FORBIDDEN_ASSIGNMENT`, `INCOMPLETE_LOCATION`, `NOT_FOUND`.
