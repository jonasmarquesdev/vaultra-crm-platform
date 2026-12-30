---
sidebar_label: Identidade visual
sidebar_position: 4
description: Logo, cores, tipografia, componentes, textos da interface e voz das apresentações do Vaultra.
---

# Identidade visual — Vaultra CRM

![Capa da identidade Vaultra](../identidade-visual/imagens/capa.png)

Vaultra é o CRM das consultorias financeiras: leads, funil de vendas, follow-ups e atendimento pelo WhatsApp num só
lugar. A identidade junta as duas metades do nome, **cofre** (*vault*: guarda, sigilo, confiança) e **ultra** (ir além,
resultado): o verde-cofre dá a estrutura e o ouro marca o que rende.

> Relacionamentos que rendem.

No código, a fonte da verdade das cores é [globals.css](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/app/globals.css). Esta página explica as
regras e onde cada peça está (seção [No código](#no-código)).

## Essência

| Atributo | O que significa na interface |
| --- | --- |
| **Confiável** | Superfícies calmas, contraste alto, nada pisca. A consultoria guarda dados financeiros de clientes; a ferramenta tem de parecer à altura. |
| **Direta** | Um botão principal por tela, rótulos que começam por verbo, números alinhados e legíveis de relance. |
| **Orientada a resultado** | O ouro aparece só onde há resultado: o negócio ganho, o item em que você está, a gota do símbolo. |

Fuja do "azul de banco" genérico e do visual de planilha: o Vaultra é verde e ouro sobre um branco quente (`papel`).

## Logo

O símbolo é um **V** de duas hastes de ponta arredondada (as paredes do funil) com uma **gota de ouro** logo abaixo: o
negócio fechado que o funil entrega. Isolado, o símbolo fica num container quadrado `cofre-900` com cantos de 25% do lado.

Na assinatura, **o símbolo é o V do nome**: ele ocupa a altura de uma maiúscula (do topo das ascendentes de `l` e `t`
até a linha de base, onde assenta a gota) e o resto, `aultra`, segue em minúsculas com o mesmo traço monolinear de
pontas redondas. A assinatura não tem container e nunca repete o V: nada de símbolo ao lado da palavra `vaultra`.

| Versão | Arquivo | Quando usar |
| --- | --- | --- |
| ![Logo](../identidade-visual/logos/vaultra-logo.svg) | [vaultra-logo.svg](../identidade-visual/logos/vaultra-logo.svg) | Assinatura principal sobre fundos claros (`papel`, `card`, documentos): hastes e `aultra` em `cofre-900`, gota em `ouro-500`. |
| ![Símbolo](../identidade-visual/logos/vaultra-simbolo.svg) | [vaultra-simbolo.svg](../identidade-visual/logos/vaultra-simbolo.svg) | Favicon, ícone do app, avatar em redes sociais. |
| ![Símbolo mono](../identidade-visual/logos/vaultra-simbolo-mono.svg) | [vaultra-simbolo-mono.svg](../identidade-visual/logos/vaultra-simbolo-mono.svg) | Uma tinta só (`cofre-900`): impressão em uma cor, documentos em preto e branco. |
| — | [vaultra-logo-negativo.svg](../identidade-visual/logos/vaultra-logo-negativo.svg) | Sobre `brand`, `sidebar` e fundos escuros: hastes e `aultra` em `papel`, gota em `ouro-500`. É a versão da barra lateral aberta e do login. |
| — | [vaultra-simbolo-negativo.svg](../identidade-visual/logos/vaultra-simbolo-negativo.svg) | Símbolo sem container, sobre superfícies de marca (barra lateral recolhida). |

As versões negativas são claras e não aparecem sobre o fundo branco desta página; veja-as na
[barra lateral](#componentes). A assinatura anterior (símbolo ao lado da palavra `vaultra`) fica guardada só como
referência em [vaultra-logo-antigo.svg](../identidade-visual/logos/vaultra-logo-antigo.svg) e
[vaultra-logo-negativo-antigo.svg](../identidade-visual/logos/vaultra-logo-negativo-antigo.svg); não use.

- **Tamanho mínimo:** símbolo com 16px de lado; assinatura com 96px de largura. Abaixo disso, só o símbolo.
- **Área de proteção:** 25% da altura do símbolo em volta da marca (9px numa assinatura de 36px de altura).
- **No texto corrido** o nome é **Vaultra**, com V maiúsculo, como na assinatura. Nunca "VAULTRA" nem "vaultra".
- **Não faça:** recolorir a gota (sempre `ouro-500`, exceto na versão mono); esticar, girar, contornar ou pôr sombra ou
  gradiente; usar a versão positiva sobre fundo escuro; separar o símbolo de `aultra` ou pô-lo ao lado da palavra
  inteira; trocar o símbolo por um ícone genérico (maleta, cifrão, gráfico).
- Copie os arquivos, nunca redesenhe: o traço das hastes (7,25 em 48) e as pontas redondas fazem parte da marca.

## Cor

### Paleta da marca

Estas cores não viram classes do Tailwind; elas alimentam os tokens semânticos abaixo e o logo.

| Token | Hex | Uso |
| --- | --- | --- |
| `cofre-950` | `#06241D` | Texto sobre ouro. |
| `cofre-900` | `#0B3B31` | A cor da marca: símbolo, `primary`, `sidebar` e `brand` no tema claro. |
| `cofre-700` | `#145C4C` | `brand` no tema escuro. |
| `cofre-500` | `#1E8C71` | Anel de foco no claro e série principal dos gráficos. |
| `cofre-300` | `#6FC3A6` | `primary` e anel de foco no tema escuro. |
| `cofre-100` | `#D5EEE4` | Tinta clara de alívio em ilustrações e capas. |
| `cofre-50` | `#EEF7F3` | Fundos de destaque grandes (estados vazios ilustrados). |
| `ouro-700` | `#875A0A` | O único ouro legível como texto sobre fundo claro (`warning`). |
| `ouro-500` | `#E3A72F` | A gota do símbolo e o item ativo da barra lateral. |
| `ouro-300` | `#F2C266` | `warning` no tema escuro. |
| `ouro-100` | `#FBEFD3` | `warning-soft` no tema claro. |
| `papel` | `#F7F6F2` | Fundo claro da página e traço do logo negativo. |
| `grafite` | `#15201C` | Texto principal no tema claro. |

### Tokens semânticos

Os nomes são os do shadcn/ui, então cada token vira classe do Tailwind (`bg-primary`, `text-muted-foreground`…).

| Token | Claro | Escuro | Uso |
| --- | --- | --- | --- |
| `background` | `#F7F6F2` | `#0B1311` | Fundo da página. |
| `foreground` | `#15201C` | `#E6EEEA` | Texto principal. |
| `card` / `popover` | `#FFFFFF` | `#111B18` / `#131E1B` | Cards, tabelas, colunas do funil / menus. |
| `primary` | `#0B3B31` | `#6FC3A6` | Ação principal, badge "Cliente", links. |
| `primary-foreground` | `#F3FAF7` | `#06241D` | Texto sobre `primary`. |
| `secondary` | `#ECEFEB` | `#1A2522` | Botão secundário. |
| `muted` | `#EDEFEB` | `#18221F` | Hover de linhas, skeleton, badge neutro. |
| `muted-foreground` | `#58645F` | `#97A8A1` | Texto secundário. Nunca dentro da barra lateral. |
| `accent` | `#E3F1EB` | `#173029` | Item em foco em menus e comandos. |
| `destructive` | `#BF3329` | `#F07263` | Erro, validação, Excluir, assinatura Cancelada. |
| `border` | `#E0E4DF` | `#24312D` | Divisórias e bordas de tabela. |
| `input` | `#808B86` | `#5F706A` | Borda de campos (≥ 3:1). |
| `ring` | `#1E8C71` | `#6FC3A6` | Anel de foco. |
| `sidebar` | `#0B3B31` | `#071C17` | Barra lateral, verde nos dois temas. |
| `sidebar-foreground` | `#DCEBE5` | `#D3E5DE` | Itens da barra lateral. |
| `sidebar-muted-foreground` | `#9EC1B4` | `#8DB3A5` | Texto secundário na barra (empresa, grupos, cargo). |
| `sidebar-primary` / `sidebar-ring` | `#E3A72F` | `#E3A72F` | Ícone do item ativo / foco na barra. |
| `sidebar-accent` | `#14503F` | `#0F3229` | Fundo do item ativo e do hover. |
| `sidebar-border` | `#1B4C40` | `#12332B` | Divisórias na barra. |
| `brand` / `brand-foreground` | `#0B3B31` / `#F7F6F2` | `#145C4C` / `#F7F6F2` | Superfície de marca (login, cadastro), balão enviado no Atendimento e texto sobre eles. |
| `brand-accent` | `#E3A72F` | `#F2C266` | Ouro sobre `brand`: o tique de lida no Atendimento. |
| `success` / `success-soft` | `#16704F` / `#DFF2E9` | `#7ED6B2` / `#0F2E24` | Qualificado, assinatura Ativa, conexão ativa, WhatsApp no histórico. |
| `warning` / `warning-soft` | `#875A0A` / `#FBEFD3` | `#F2C266` / `#2E2410` | Em contato, Pagamento pendente, atrasos, Nota e Atendimento no histórico. |
| `info` / `info-soft` | `#1D5E8A` / `#E2EEF7` | `#8DC3EA` / `#10283A` | Lead Novo; Reunião, Ligação e E-mail no histórico. |
| `avatar-violet` / `avatar-violet-soft` | `#6B3F99` / `#EFE7F6` | `#C9A8EA` / `#231A31` | Só avatares: o quinto tom de identificação. |

### Regras

1. **Verde-cofre é a estrutura.** `primary`, `sidebar` e `brand`. **No máximo um botão `primary` por tela**; o resto é
   `outline`, `secondary` ou `ghost`.
2. **Ouro é escasso.** Gota do símbolo, ícone do item ativo da barra (`sidebar-primary`), tique de mensagem lida
   (`brand-accent`, só sobre `brand`) e série de ganhos (`chart-2`). `ouro-500` **nunca é texto sobre fundo claro**
   (2,1:1); para texto de atenção use `text-warning`.
3. **A barra lateral é verde nos dois temas.** Dentro dela, só tokens `sidebar-*`: texto secundário é
   `text-sidebar-muted-foreground`, nunca `text-muted-foreground`, que some sobre o verde.
4. **`destructive` é só para erro e ação destrutiva.** Perder um negócio não é erro ("Perdido" usa `chart-3`) e atraso
   é atenção, não erro (usa `warning`).
5. **Contraste:** todo texto tem ≥ 4,5:1 sobre o fundo onde é usado, nos dois temas; borda de campo e anel de foco têm
   ≥ 3:1.

### Status

Badge sempre com o rótulo em texto: a cor reforça, nunca substitui.

![Badges de status](../identidade-visual/imagens/badges.png)

| Contexto | Status | Variante do `Badge` |
| --- | --- | --- |
| Lead | Novo | `info` |
| Lead | Em contato | `warning` |
| Lead | Qualificado | `success` |
| Lead | Cliente | `default` (sólido, o único: é o objetivo) |
| Lead | Desqualificado | `muted` |
| Assinatura | Ativa | `success` |
| Assinatura | Pagamento pendente | `warning` (o aviso no topo usa `Alert` `warning`) |
| Assinatura | Aguardando ativação | `muted` |
| Assinatura | Cancelada | `destructive` |
| Follow-up | Atrasado | `warning` |
| Conexão do Atendimento | Tempo real | `success` |
| Conexão do Atendimento | Conectando... | `warning` |
| Conexão do Atendimento | Desconectado | `destructive` |

A origem do lead usa o mesmo formato, mas neutra: variante `outline` com ícone (`LeadSourceBadge`). Assim, na lista de
leads, só o status tem cor.

### Gráficos

Séries em ordem fixa, nunca recicladas: **Em aberto = `chart-1`** (verde), **Ganhos = `chart-2`** (ouro),
**Perdidos = `chart-3`** (azul-ardósia); `chart-4` (argila) e `chart-5` (violeta) para outras séries. Uma sexta série
vira "Outros". As bolinhas das colunas do funil usam as mesmas cores.

| Token | Claro | Escuro |
| --- | --- | --- |
| `chart-1` | `#1E8C71` | `#1E8C71` |
| `chart-2` | `#BD8414` | `#C99023` |
| `chart-3` | `#3F6DB5` | `#5B8BD6` |
| `chart-4` | `#B8643A` | `#D07A50` |
| `chart-5` | `#8B5CB5` | `#A57BD0` |

A paleta foi validada nos dois temas: faixa de luminosidade, croma, separação para daltonismo (ΔE ≥ 10) e ≥ 3:1 sobre
`card`. Com duas séries ou mais há legenda; valores e rótulos usam as cores de texto, nunca a cor da série; toda barra
tem tooltip.

Nas barras horizontais, o valor fica no fim da barra e substitui o eixo e as linhas de grade ("52 · 6 ganhas"). A barra
de progresso do dashboard usa `chart-1` sobre `muted` e nunca aparece sem o número ao lado.

### Avatares

Pessoas (leads, clientes, contatos e usuários) aparecem com o componente `PersonAvatar`: círculo com as iniciais em
peso 500 sobre um de cinco tons, nesta ordem: `info`, `warning`, `success`, `avatar-violet` e `muted` (texto no tom,
fundo no `-soft`). O tom sai de um hash do id da pessoa, então ela tem a mesma cor em todas as telas; sem id, sai do
nome. Vermelho fica de fora, porque `destructive` é só para erro. Na barra lateral o avatar usa `sidebar-accent`, como
manda a regra 3. Sem nome, mostra o ícone `User`; quando não há pessoa nenhuma, como em "Sem responsável", o fundo é
sempre `muted`. A cor só identifica, nunca indica status. O avatar é decorativo quando o nome aparece ao lado. Sozinho
num botão, como o do menu do usuário no topo, o botão leva o nome no `aria-label` e no `title`.

Um ponto `success` no canto inferior direito diz que a pessoa está presente, como em "Na conversa", no Atendimento.
Avatares em grupo ficam lado a lado, sem sobrepor, para as iniciais e o ponto aparecerem inteiros. O último lugar conta
os que não couberam ("+2").

## Tipografia

**Geist** para tudo e **Geist Mono** só para identificadores técnicos, carregadas via `next/font` em
[layout.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/app/layout.tsx).

| Estilo | Tamanho / altura / peso | Tailwind no app | Uso |
| --- | --- | --- | --- |
| Display | 44 / 48 / 600 | — | Marketing e capas. Nunca dentro das telas do CRM. |
| Título da página | 24 / 32 / 600 | `text-2xl font-semibold tracking-tight` | Um por tela ("Funil de vendas"). |
| KPI | 24 / 32 / 500 | `text-2xl tabular-nums` | Valores do dashboard. |
| Título de seção | 16 / 22 / 500 | `CardTitle` (`text-base font-medium`) | Card, sheet e diálogo. |
| Corpo forte | 14 / 20 / 500 | `text-sm font-medium` | Rótulos, botões, nomes em listas. |
| Corpo | 14 / 20 / 400 | `text-sm` | Texto padrão. |
| Legenda | 12 / 16 / 400 | `text-xs` | Descrições curtas, datas relativas; badges em 500. |
| Mono | 13 / 20 / 400 | `font-mono` | Phone Number ID do WhatsApp, chaves. Nunca valores em reais. |

- **Números** em colunas, cards e no funil usam `tabular-nums`, para os dígitos se alinharem.
- **Formatos pt-BR** (helpers de [format.ts](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/lib/format.ts)): moeda `R$ 15.000,50`; compacto
  `R$ 245,3 mil`; data `14/12/2026`; data e hora `14/12/2026, 15:30`; telefone `(11) 98888-7777`, mascarado como
  `(11) 9••••-7777` (componente `PhoneNumber`); porcentagem `32,5%`, ou `11%` em frases
  (`formatWholePercent`); quantidades concordam com o número (`formatCount`: "1 atrasado", "2 atrasados").
- **Caixa de frase** em títulos, botões e menus: "Nova oportunidade", não "Nova Oportunidade".
- Peso 600 só no display e no título da página; o resto da hierarquia vem de tamanho e cor.

## Forma e espaço

- **Raios:** `rounded-lg` (10px) em botões, campos e selects; `rounded-xl` (14px) em cards, colunas do funil, sheets e
  diálogos; `rounded-md` (8px) em itens de menu e da barra lateral; pílula só em badges e círculo só em avatares,
  nos ícones da linha do tempo e no botão de enviar do Atendimento, ecoando as pontas redondas do símbolo.
- **Espaço** em passos de 4px: `gap-2` (8px) entre ícone e texto, `gap-3` (12px) entre campos, `p-4`/`gap-4` (16px) em
  cards e entre cards, `p-6` (24px) nas margens da página.
- **Densidade:** controles com 32px de altura (`h-8`); linhas de tabela compactas. É uma ferramenta de uso diário.
- **Borda antes de sombra.** Cards têm contorno de 1px (`ring-foreground/10`), sem sombra. O card de oportunidade, que
  é arrastável, tem só `shadow-xs`; sombra forte fica para o que flutua: menus, popovers e o card sendo arrastado no
  funil (`shadow-lg`).

## Iconografia

- **lucide-react**, traço 2, 16px (`size-4`), sempre em `currentColor`.
- Ícones decorativos em cards de KPI usam `text-muted-foreground`; o do item ativo na barra lateral usa
  `text-sidebar-primary` (ouro).
- Navegação: Dashboard `LayoutDashboard`, Leads `UserRoundSearch`, Funil `KanbanSquare`, Follow-ups `CalendarClock`,
  Atendimento `MessagesSquare`, Equipe `Users`, Assinatura `CreditCard`, WhatsApp `MessageCircle`.
- Ícone sozinho só em botão quadrado com `aria-label` e tooltip (Atualizar).
- **Sem emoji na interface**, nem em estados vazios nem em toasts: o tom vem das palavras.

## Textos da interface

Como o app escreve nas telas. A voz das apresentações do produto está em [Voz e tom](#voz-e-tom).

Português do Brasil, tratando por **você**, frases curtas, sem ponto de exclamação. Termos consagrados ficam em inglês
(lead, follow-up, dashboard, WhatsApp); o resto em português.

- **Ações começam por verbo:** "Nova oportunidade", "Cadastrar lead", "Abrir conversa", "Atualizar".
- **Confirmações são curtas, no particípio:** "Lead cadastrado", "Oportunidade atualizada", "Follow-up concluído".
- **Erros dizem o que aconteceu** e, quando dá, o que fazer: "A assinatura da empresa não está ativa.", "Todos os
  assentos estão em uso. Aumente a quantidade em Configurações › Assinatura."
- **Estados vazios orientam:** "Arraste oportunidades para cá", "Nenhum follow-up pendente para hoje."
- **Validação** fala do campo, não da pessoa: "Informe o nome", "E-mail inválido".

## Foco e estados

- **Foco pelo teclado:** borda `ring` + halo de 3px em `ring` a 50%. Na barra lateral, `sidebar-ring`.
- **Hover:** `muted` em ghost e outline; o próprio tom mais claro em primary; `sidebar-accent` na barra lateral.
- **Desabilitado:** opacidade 50%. Em carregamento o rótulo muda ("Salvando…") e o botão fica desabilitado.
- **Inválido:** borda `destructive` + halo a 20%, com a mensagem logo abaixo em `destructive`.

## Componentes

Referência visual no tema claro. No app são os componentes shadcn de `frontend/src/components/ui`, com estes tokens.

**Botões:** primário (no máximo um por tela), outline, secundário, ghost, destrutivo e link; foco, carregando e só ícone.

![Botões](../identidade-visual/imagens/botoes.png)

**Cards de KPI:** rótulo e ícone em `muted-foreground`, valor em `tabular-nums`, dica de atenção em `warning`.
Numa proporção, como a taxa de conversão, uma barra de progresso acompanha o valor. Os cartões em reais são mais largos,
para o valor caber inteiro.

![Cards de KPI](../identidade-visual/imagens/cards-kpi.png)

**Campos:** repouso com ajuda, foco e erro.

![Campos de formulário](../identidade-visual/imagens/campos.png)

**Barra lateral:** assinatura negativa, cartão da empresa com iniciais, nome e cidade (recolhida, só o símbolo e as
iniciais), grupos Comercial e Configurações, item ativo com ícone em ouro e, no rodapé, a
pessoa com o cargo (ou o perfil, quando não há cargo). O cartão abre a lista de empresas da pessoa, com as
excluídas num grupo à parte e a opção Criar empresa no fim para o administrador.

![Barra lateral](../identidade-visual/imagens/barra-lateral.png)

## Voz e tom

Esta seção vale para a **geração de voz** nas apresentações do produto: a narração do
[vídeo de apresentação](./index.mdx#apresentação),
demos gravadas e pitch. Serve para escolher e configurar a voz na ferramenta de IA e para escrever o roteiro. O texto
das telas segue [Textos da interface](#textos-da-interface).

| Atributo | Como soa |
| --- | --- |
| **Confiável** | Calma e firme, em ritmo estável. Soa como um consultor experiente explicando, não como locutor de comercial. |
| **Direta** | Uma ideia por frase, sem rodeio e sem jargão de marketing. |
| **Orientada a resultado** | A ênfase cai no ganho: o negócio fechado, o retorno que não foi esquecido. |

**Configuração da voz**

- Português do Brasil, sotaque neutro, sem regionalismo marcado.
- Voz adulta, de timbre médio, e a mesma em todas as peças. Quando a voz for escolhida, registre aqui a ferramenta, o
  nome da voz e os ajustes usados.
- Ritmo de conversa, por volta de 140 a 160 palavras por minuto. Pausa curta entre frases e mais longa a cada troca
  de tela.
- Entonação estável, sem euforia. Nas ferramentas com esses controles, use estabilidade alta e expressividade baixa.

**Roteiro**

- Fale com **você**: o dono ou o gestor da consultoria.
- Frases curtas, que caibam numa respiração. Prefira o ponto final à vírgula longa: a pausa sai no lugar certo.
- Sem ponto de exclamação, nem no roteiro: a ferramenta de voz exagera a entonação.
- Primeiro o resultado, depois o recurso: "Nenhum retorno fica esquecido. Os follow-ups aparecem no dia certo."
- Use os nomes das telas como estão no app: Dashboard, Leads, Funil, Follow-ups, Atendimento.
- Escreva números, valores e datas por extenso quando a ferramenta ler errado: "R$ 15.000" vira "quinze mil reais".
- Feche com o slogan, sem variação: "Relacionamentos que rendem."

**Pronúncia**

| Termo | Como falar |
| --- | --- |
| Vaultra | vól-tra, com o *vault* do inglês |
| CRM | cê-erre-eme |
| lead, leads | líd, líds |
| follow-up | fó-lou-âp |
| dashboard | déch-bórd |
| WhatsApp | uats-áp |

Se a ferramenta pronunciar errado, escreva a forma falada só no texto enviado a ela. Legendas e telas mantêm a grafia
normal.

## No código

| O quê | Onde |
| --- | --- |
| Tokens de cor (`:root` claro, `.dark` escuro) e classes do Tailwind (`@theme inline`) | [globals.css](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/app/globals.css) |
| Logo: `VaultraLogo` (assinatura), `VaultraSymbol`; a assinatura antiga fica em [vaultra-logo-antigo.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/components/brand/vaultra-logo-antigo.tsx), só como referência | [vaultra-logo.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/components/brand/vaultra-logo.tsx) |
| Favicon | [icon.svg](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/app/icon.svg) |
| Variantes `success`, `warning`, `info`, `muted` do `Badge`; `warning` do `Alert` | [badge.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/components/ui/badge.tsx), [alert.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/components/ui/alert.tsx) |
| Mapa de status de lead e de assinatura | [lead-status-badge.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/leads/components/lead-status-badge.tsx), [subscription-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/billing/components/subscription-view.tsx) |
| Cores das etapas nos gráficos e no funil | [pipeline-charts.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/dashboard/components/pipeline-charts.tsx), [pipeline-column.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/pipeline/components/pipeline-column.tsx) |
| Barra lateral, seletor de empresa e menu do usuário | [app-sidebar.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/app-sidebar.tsx), [tenant-switcher.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/tenant-switcher.tsx), [user-menu.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/user-menu.tsx) |
| Login e cadastro sobre a superfície da marca | [layout.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/app/%28auth%29/layout.tsx) |

- Cor nova entra como token em `globals.css` (nos dois temas) e no `@theme inline`; não use cores soltas do Tailwind
  (`bg-sky-500`, `text-emerald-700`) nem hex nos componentes. A exceção é o logo, que é arte de cor fixa.
- O tema escuro tem todos os tokens definidos, mas o app ainda não tem seletor de tema.
- O balão enviado no Atendimento usa `brand`, não `primary`: no tema escuro, `primary` é um verde claro, e o ouro do
  tique de lida sumiria sobre ele.
