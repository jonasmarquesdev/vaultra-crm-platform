---
title: Assinatura e cobrança
sidebar_position: 10
description: Plano por assento, status da assinatura e o que cada um libera, checkout, portal, inadimplência, cancelamento e limite de assentos.
---

# Assinatura e cobrança

O Vaultra é cobrado por assento, com assinatura recorrente no Stripe. O status da assinatura decide se a equipe da empresa consegue usar o CRM.

## Plano por assento

- Existe um único plano: um preço recorrente por assento, definido no Stripe.
- Cada membro ativo da equipe ocupa um assento, inclusive os administradores. Membros desativados não contam.
- A assinatura é da empresa. Quem participa de [várias empresas](./equipe-perfis-e-acesso.md#várias-empresas) ocupa um assento em cada uma em que está ativo.
- Antes de assinar, a empresa tem 3 assentos (valor padrão).
- No checkout, a quantidade contratada é o maior valor entre 3 e o número de membros ativos.
- Depois de assinar, o limite de assentos passa a ser a quantidade contratada no Stripe, com no mínimo 1.
- O valor e a periodicidade da cobrança vêm do preço configurado no Stripe, não do CRM.
- O checkout aceita cupons de desconto do Stripe.

## Status da assinatura

| Na tela | Valor | Acesso ao CRM | Quando acontece |
|---|---|---|---|
| Aguardando ativação | `INCOMPLETE` | Bloqueado | Empresa recém-cadastrada, antes do primeiro pagamento. Também quando o Stripe marca a assinatura como incompleta ou pausada |
| Ativa | `ACTIVE` | Liberado | Checkout pago, ou fatura paga depois de uma falha. Assinatura em período de teste no Stripe também conta como Ativa |
| Pagamento pendente | `PAST_DUE` | Liberado | A cobrança de uma fatura falhou e o Stripe ainda não encerrou a assinatura |
| Cancelada | `CANCELED` | Bloqueado | O Stripe encerrou a assinatura |

```mermaid
stateDiagram-v2
    state "Aguardando ativação (INCOMPLETE)" as INCOMPLETE
    state "Ativa (ACTIVE)" as ACTIVE
    state "Pagamento pendente (PAST_DUE)" as PAST_DUE
    state "Cancelada (CANCELED)" as CANCELED

    [*] --> INCOMPLETE: empresa cadastrada
    INCOMPLETE --> ACTIVE: checkout pago
    ACTIVE --> PAST_DUE: cobrança da fatura falhou
    PAST_DUE --> ACTIVE: fatura paga
    ACTIVE --> CANCELED: Stripe encerrou a assinatura
    PAST_DUE --> CANCELED: Stripe encerrou a assinatura
    CANCELED --> ACTIVE: novo checkout pago
```

O diagrama mostra o caminho comum. A tabela de correspondência com o Stripe, abaixo, cobre os demais casos.

- A tela Assinatura mostra o status, "Assentos em uso" (ocupados / contratados, com barra de progresso) e "Período atual até" com a data, quando o Stripe informa o fim do período.
- Fora do status Ativa, todas as telas mostram um aviso no topo:

| Status | Título do aviso | Texto |
|---|---|---|
| Aguardando ativação | Assinatura ainda não ativada | Conclua a assinatura para liberar o uso do CRM pela equipe. |
| Pagamento pendente | Pagamento pendente | Não conseguimos cobrar a última fatura. Atualize a forma de pagamento para evitar o bloqueio. |
| Cancelada | Assinatura cancelada | O acesso ao CRM está bloqueado até que uma nova assinatura seja feita. |

- Para Vendedor e Atendente, o aviso termina com "Fale com o administrador da sua empresa." O Administrador vê o botão Ver assinatura.

### Como o status muda

- O status, os assentos e o fim do período vêm sempre da assinatura no Stripe. Eles são atualizados quando o Stripe avisa o CRM: no fim do checkout e a cada mudança na assinatura.
- Uma falha na cobrança de fatura só muda Ativa para Pagamento pendente.
- Uma fatura paga só muda Pagamento pendente para Ativa.
- O encerramento da assinatura atual muda o status para Cancelada.
- O encerramento de uma assinatura antiga da mesma empresa (por exemplo, a que foi cancelada antes de a empresa assinar de novo) não altera o status.
- O Stripe pode enviar avisos repetidos ou fora de ordem. Cada aviso é processado uma única vez (ver [arquitetura](../tecnico/arquitetura.md), seção 4).

Correspondência entre o status no Stripe e o status no CRM:

| Status no Stripe | Status no CRM |
|---|---|
| `active`, `trialing` | Ativa |
| `past_due`, `unpaid` | Pagamento pendente |
| `canceled`, `incomplete_expired` | Cancelada |
| `incomplete`, `paused` e qualquer outro | Aguardando ativação |

## O que continua liberado com a assinatura bloqueada

Vale para Aguardando ativação e Cancelada. Pagamento pendente não bloqueia nada.

- Continua liberado:
  - entrar, renovar a sessão e sair;
  - a tela Assinatura: todos os perfis veem a situação, e o Administrador assina ou abre o portal;
  - Configurações › Empresa, só para o Administrador, que ali também pode excluir a empresa;
  - trocar de empresa, criar outra e sair da empresa;
  - os avisos automáticos do Stripe, que atualizam o status;
  - o recebimento de mensagens do WhatsApp, que continuam sendo registradas e podem criar leads (ver A confirmar).
- Fica bloqueado todo o resto: Dashboard, Leads, Funil, Clientes, Follow-ups, Atendimento, Equipe, Configurações › WhatsApp, Configurações › Serviços e as atualizações em tempo real.
- Ao tentar usar algo bloqueado, o CRM mostra "A assinatura da empresa não está ativa." e leva a pessoa para a tela Assinatura, qualquer que seja o perfil. Quem está em Configurações › Empresa continua nela.
- Nota para devs: o bloqueio responde HTTP 402 com o código `SUBSCRIPTION_INACTIVE` e o status atual em `subscriptionStatus`.

## Início da assinatura (checkout)

- Só o Administrador assina, pelo botão Assinar agora, na tela Assinatura.
- O botão aparece nos status Aguardando ativação e Cancelada.
- O CRM abre o checkout do Stripe com a quantidade de assentos já definida: o maior valor entre 3 e o número de membros ativos.
- No primeiro checkout, o CRM cadastra a empresa como cliente no Stripe, com o nome da empresa e o e-mail do administrador que clicou. Nos próximos, reaproveita o mesmo cadastro.
- Ao voltar do Stripe:
  - pagamento concluído: "Pagamento concluído! A ativação é confirmada pelo Stripe em alguns segundos." A tela recarrega o status logo em seguida;
  - checkout abandonado: "Checkout cancelado. Nenhuma cobrança foi feita."
- O status só muda quando o Stripe confirma o pagamento ao CRM. O botão Atualizar recarrega a situação.
- Com a assinatura Ativa ou em Pagamento pendente, não é possível abrir outro checkout: "A empresa já possui assinatura. Use o portal para alterar plano ou assentos."

## Portal: assentos, cartão e faturas

- O botão Gerenciar pagamento e assentos abre o portal do cliente no Stripe.
- Só o Administrador usa o portal. O botão só aparece depois que a empresa iniciou um checkout.
- No portal, a empresa troca o cartão, vê as faturas, altera a quantidade de assentos e cancela a assinatura, conforme o que estiver habilitado no portal do Stripe.
- Uma mudança de assentos feita no portal chega ao CRM pelo aviso do Stripe e vira o novo limite.
- Sem checkout iniciado, o portal é recusado com "A empresa ainda não iniciou uma assinatura".

## Inadimplência e tolerância

- Quando a cobrança de uma fatura falha, a assinatura passa de Ativa para Pagamento pendente.
- Em Pagamento pendente, a equipe continua usando o CRM normalmente. O aviso no topo pede para atualizar a forma de pagamento.
- Nessa passagem, os administradores também recebem uma [notificação](./notificacoes.md) no sino.
- Quando a fatura é paga, a assinatura volta para Ativa.
- O CRM não tem prazo próprio de tolerância. O acesso continua enquanto o Stripe mantiver a assinatura em `past_due` ou `unpaid`.
- O bloqueio só acontece quando o Stripe encerra a assinatura (Cancelada). O que o Stripe faz depois das novas tentativas de cobrança (encerrar, marcar como não paga ou manter pendente) é configuração do Stripe (ver A confirmar).

## Cancelamento

- O cancelamento é feito pelo portal do Stripe.
- O CRM bloqueia quando o Stripe encerra a assinatura e o status vira Cancelada. Enquanto o Stripe mantiver a assinatura ativa, como num cancelamento agendado para o fim do período, o acesso continua.
- Com a assinatura Cancelada, os dados da empresa continuam guardados. A equipe consegue entrar, mas só usa a tela Assinatura (e o Administrador, também Configurações › Empresa).
- Cancelar não apaga nada, e não há prazo para isso. Para apagar os dados, o Administrador exclui a empresa depois do cancelamento (ver [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md), seção Excluir a empresa).
- Um pagamento concluído depois da exclusão, por um checkout que já estava aberto, restaura a empresa: ninguém paga por uma empresa que será apagada.
- Para voltar, o Administrador usa Assinar agora. Um novo checkout cria uma nova assinatura, com a quantidade de assentos da regra do checkout (o maior valor entre 3 e os membros ativos).
- Com a assinatura bloqueada, a tela Equipe também fica bloqueada. Não é possível desativar membros antes de assinar de novo.

## Limite de assentos

- O limite é conferido ao criar e ao reativar membros. Sem assento livre, a ação é recusada com "Limite de N usuários do plano atingido. Aumente os assentos na assinatura."
- Desativar um membro libera um assento na hora.
- Mudar o perfil de um membro não altera a ocupação.
- Reduzir os assentos no portal para menos do que o número de membros ativos não desativa ninguém. A redução só impede novos membros e reativações até haver assento livre.
- O limite vale mesmo com o bloqueio por assinatura desligado (ver Modo de desenvolvimento sem cobrança).
- A tela Equipe e as mensagens de assento estão em [Equipe, perfis e acesso](./equipe-perfis-e-acesso.md).

## Quem pode fazer o quê

| Ação | Administrador | Vendedor | Atendente |
|---|---|---|---|
| Ver status, assentos em uso e fim do período | Sim | Sim | Sim |
| Ver o item Assinatura no menu | Sim | Não | Não |
| Assinar (checkout) | Sim | Não | Não |
| Abrir o portal (cartão, faturas, assentos e cancelamento) | Sim | Não | Não |

- Vendedor e Atendente chegam à tela Assinatura quando a assinatura está bloqueada. Ali, veem a situação e o texto "Somente o administrador da empresa pode alterar a assinatura."

## Modo de desenvolvimento sem cobrança

Nota para devs:

- Com `BILLING_ENFORCE_SUBSCRIPTION=false`, o bloqueio por assinatura fica desligado: todas as empresas usam o CRM, com qualquer status. O padrão é `true`.
- O status continua aparecendo, e o aviso "Assinatura ainda não ativada" continua no topo das telas.
- O limite de assentos continua valendo. Empresas novas começam com `BILLING_DEFAULT_SEATS` assentos (padrão 3). Mudar essa variável não altera as empresas já criadas.
- Sem `STRIPE_SECRET_KEY` ou `STRIPE_PRICE_ID`, Assinar agora é recusado com o código `STRIPE_NOT_CONFIGURED`. Falhas de comunicação com o Stripe usam o código `STRIPE_ERROR`.
- Sem `STRIPE_WEBHOOK_SECRET`, os avisos do Stripe não são aceitos e o status não muda.
- Passo a passo do Stripe em modo de teste: [arquitetura](../tecnico/arquitetura.md), seção Próximos passos.

## Limitações atuais

- A tela não mostra cancelamento agendado nem faturas. As faturas ficam no portal do Stripe.
- O status depende dos avisos do Stripe. Se um aviso atrasar, a tela mostra o status anterior até ele chegar.
- Não há modo somente leitura: com a assinatura bloqueada, a equipe não consegue nem consultar os dados.
- Com a assinatura bloqueada, o administrador não consegue gerenciar a equipe nem as configurações de WhatsApp e Serviços.
- Há um único plano, sem diferença de funcionalidades entre planos.
- O CRM não tem prazo próprio de tolerância para inadimplência.
- O checkout não define período de teste.

## A confirmar

- **Prazo de tolerância e `unpaid`.** O prazo depende das novas tentativas e da ação final configuradas no Stripe. Como `unpaid` conta como Pagamento pendente, uma assinatura não paga mantém o acesso sem limite de tempo se o Stripe estiver configurado para marcar a assinatura como não paga em vez de encerrá-la. Decidir se `unpaid` deve bloquear.
- **Reassinatura depois do cancelamento.** O novo checkout cobra todos os membros ativos (no mínimo 3), e a empresa não consegue desativar membros antes, porque a tela Equipe está bloqueada.
- **WhatsApp com a assinatura bloqueada.** Mensagens continuam sendo recebidas e criando leads, e o administrador não consegue desligar o canal nesse estado (ver [Atendimento (WhatsApp)](./atendimento-whatsapp.md)).
- **Retenção de dados após o cancelamento.** Os dados de uma empresa cancelada ficam guardados sem prazo até um administrador excluí-la. Falta definir se haverá um prazo de guarda e uma forma de exportar os dados antes da exclusão.
- **Periodicidade.** Quando não há período informado, a tela diz "Cobrança mensal recorrente via Stripe", mas a periodicidade vem do preço configurado no Stripe.
- **Cobrança proporcional.** Se a mudança de assentos no meio do período é cobrada de forma proporcional depende da configuração do portal do Stripe, não do CRM.

## Onde está no código

- [BillingService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/BillingService.java) e [BillingController](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/BillingController.java): situação da assinatura, checkout e portal.
- [StripeWebhookService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/StripeWebhookService.java): mudanças de status a partir dos avisos do Stripe.
- [StripeSubscriptionMapper](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/StripeSubscriptionMapper.java): correspondência entre os status do Stripe e do CRM.
- [StripeGateway](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/billing/StripeGateway.java): chamadas ao Stripe (cliente, checkout e portal).
- [SubscriptionStatus](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/SubscriptionStatus.java) e [Tenant](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/tenant/Tenant.java): status, assentos e fim do período da empresa.
- [SubscriptionAccessFilter](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/security/SubscriptionAccessFilter.java): bloqueio por assinatura e o que continua liberado.
- [TeamService](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/java/com/vaultra/crm/user/TeamService.java): limite de assentos.
- [application.yml](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/main/resources/application.yml): `BILLING_ENFORCE_SUBSCRIPTION`, `BILLING_DEFAULT_SEATS` e variáveis do Stripe.
- Telas: [subscription-view.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/billing/components/subscription-view.tsx), [subscription-banner.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/features/shell/components/subscription-banner.tsx) e [providers.tsx](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/frontend/src/components/providers.tsx) (redirecionamento quando bloqueado).
- Testes: [BillingIT](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/integration/BillingIT.java) e [StripeSubscriptionMapperTest](https://github.com/jonasmarquesdev/vaultra-crm-platform/blob/development/backend/src/test/java/com/vaultra/crm/billing/StripeSubscriptionMapperTest.java).
- Códigos de erro (para devs): `SUBSCRIPTION_INACTIVE`, `SUBSCRIPTION_ALREADY_ACTIVE`, `NO_STRIPE_CUSTOMER`, `SEAT_LIMIT_REACHED`, `STRIPE_NOT_CONFIGURED`, `STRIPE_ERROR`.
