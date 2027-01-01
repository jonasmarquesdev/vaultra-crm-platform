// Contrato da API do backend (Spring Boot). Mantenha em sincronia com os DTOs Java.

import type { Uf } from "@/lib/location";

export type Role = "ADMIN_EMPRESA" | "VENDEDOR" | "ATENDENTE";
export type SubscriptionStatus = "INCOMPLETE" | "ACTIVE" | "PAST_DUE" | "CANCELED";

export type UserRef = { id: string; name: string };
/** Totais de leads que a pessoa vê, sem filtro nem busca. */
export type LeadSummary = { total: number; newLast30Days: number };

export type LeadRef = { id: string; name: string };
export type DealRef = { id: string; title: string };

/** Cidade e estado: os dois preenchidos ou os dois nulos. */
export type CityState = {
  city: string | null;
  state: Uf | null;
};

export type TenantSummary = CityState & {
  id: string;
  name: string;
  subscriptionStatus: SubscriptionStatus;
  seatLimit: number;
  timezone: string;
  /** Empresa excluída: quando os dados serão apagados. Até lá, dá para restaurar. */
  purgeAt: string | null;
};

/** Empresa em que a pessoa pode entrar, com o perfil que ela tem lá. */
export type ActiveTenant = CityState & {
  id: string;
  name: string;
  role: Role;
  /** Como em {@link TenantSummary}. As excluídas só vêm para os administradores delas. */
  purgeAt: string | null;
};

export type MeResponse = {
  id: string;
  name: string;
  email: string;
  /** Perfil na empresa ativa. */
  role: Role;
  /** Cargo na empresa ativa, se informado. */
  jobTitle: string | null;
  /** Empresa ativa: todos os dados da sessão são dela. */
  tenant: TenantSummary;
  /** Inclui a ativa, em ordem alfabética. */
  tenants: ActiveTenant[];
};

export type TokenResponse = {
  accessToken: string;
  accessTokenExpiresAt: string;
  refreshToken: string;
  refreshTokenExpiresAt: string;
  user: MeResponse;
};

/** Erro no formato RFC 9457 (Problem Details) devolvido pelo backend. */
export type ProblemDetail = {
  type?: string;
  title?: string;
  status: number;
  detail?: string;
  code?: string;
  errors?: Record<string, string>;
  subscriptionStatus?: SubscriptionStatus;
};

export type Page<T> = {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

// Equipe
export type Member = {
  id: string;
  name: string;
  email: string;
  role: Role;
  jobTitle: string | null;
  active: boolean;
  /** Última entrada nesta empresa. */
  lastLoginAt: string | null;
  createdAt: string;
};

export type CreateMemberRequest = {
  name: string;
  email: string;
  password: string;
  role: Role;
  jobTitle?: string;
};

/** Com conta existente, o nome e a senha enviados são ignorados: valem os da pessoa. */
export type AddedMember = { member: Member; existingAccount: boolean };

export type UpdateMemberRequest = {
  role?: Role;
  active?: boolean;
  /** Vazio apaga o cargo. */
  jobTitle?: string;
};

// Catálogo de interesses/serviços
export type CatalogItem = {
  id: string;
  name: string;
  position: number;
  active: boolean;
};

/** Referência a um item do catálogo dentro de outras respostas (pode estar desativado). */
export type CatalogRef = { id: string; name: string; active: boolean };

export type CatalogPresetId = "PLANEJAMENTO" | "INVESTIMENTOS" | "BPO" | "MISTO";

export type CatalogPreset = {
  id: CatalogPresetId;
  label: string;
  items: string[];
  isDefault: boolean;
};

export type CatalogItemRequest = { name: string; active?: boolean };

// Leads
export type LeadStatus = "NEW" | "CONTACTED" | "QUALIFIED" | "UNQUALIFIED" | "CUSTOMER";
export type LeadSource = "WHATSAPP" | "WEBSITE" | "REFERRAL" | "SOCIAL_MEDIA" | "EVENT" | "OTHER";
export type ClientType = "PF" | "PJ";
export type LeadTimeframe = "IMMEDIATE" | "UP_TO_3_MONTHS" | "UP_TO_12_MONTHS" | "NO_RUSH";

export type Lead = CityState & {
  id: string;
  name: string;
  phone: string | null;
  email: string | null;
  /** Profissão ou, no caso de empresa, o ramo. */
  occupation: string | null;
  source: LeadSource;
  status: LeadStatus;
  notes: string | null;
  owner: UserRef | null;
  interest: CatalogRef | null;
  clientType: ClientType | null;
  /** Patrimônio ou valor estimado. */
  estimatedValue: number | null;
  timeframe: LeadTimeframe | null;
  /** Última interação, mensagem do WhatsApp ou negócio ganho. Nulo se nunca houve contato. */
  lastContactAt: string | null;
  createdAt: string;
  updatedAt: string;
};

export type LeadRequest = {
  name: string;
  phone?: string | null;
  email?: string | null;
  occupation?: string | null;
  city?: string | null;
  state?: Uf | null;
  source: LeadSource;
  status?: LeadStatus;
  notes?: string | null;
  ownerId?: string | null;
  interestId?: string | null;
  clientType?: ClientType | null;
  estimatedValue?: number | null;
  timeframe?: LeadTimeframe | null;
};

// Funil
export type StageType = "OPEN" | "WON" | "LOST";

export type Stage = {
  id: string;
  name: string;
  position: number;
  type: StageType;
};

export type Deal = {
  id: string;
  title: string;
  value: number;
  stageId: string;
  lead: LeadRef;
  /** Interesse principal do lead. */
  interest: CatalogRef | null;
  owner: UserRef | null;
  expectedCloseDate: string | null;
  closedAt: string | null;
  createdAt: string;
  updatedAt: string;
};

export type DealRequest = {
  title: string;
  leadId: string;
  stageId?: string | null;
  value: number;
  expectedCloseDate?: string | null;
  ownerId?: string | null;
};

// Follow-ups
/** Contadores do menu: tarefas atrasadas visíveis ao usuário e conversas (não mensagens) não lidas. */
export type NavigationCounts = {
  overdueFollowUps: number;
  unreadConversations: number;
};

export type FollowUpFilter = "TODAY" | "OVERDUE" | "UPCOMING" | "PENDING" | "DONE" | "ALL";
export type FollowUpStatus = "PENDING" | "DONE";
export type FollowUpKind = "FOLLOW_UP" | "REVIEW" | "RENEWAL" | "CHECK_IN";
export type Recurrence = "NONE" | "MONTHLY" | "QUARTERLY" | "SEMIANNUAL" | "ANNUAL";

export type FollowUp = {
  id: string;
  title: string;
  description: string | null;
  dueAt: string;
  status: FollowUpStatus;
  completedAt: string | null;
  overdue: boolean;
  kind: FollowUpKind;
  recurrence: Recurrence;
  assignee: UserRef;
  lead: LeadRef | null;
  deal: DealRef | null;
  createdAt: string;
};

export type FollowUpRequest = {
  title: string;
  description?: string | null;
  dueAt: string;
  leadId?: string | null;
  dealId?: string | null;
  assigneeId?: string | null;
  kind?: FollowUpKind;
  recurrence?: Recurrence;
};

// Atendimento (WhatsApp)
export type ConversationStatus = "OPEN" | "CLOSED";
/** Abas da caixa. MINE: abertas sob a responsabilidade de quem está usando. */
export type ConversationFilter = "OPEN" | "MINE" | "CLOSED";
export type ConversationCounts = { open: number; mine: number };
export type MessageDirection = "INBOUND" | "OUTBOUND";
export type MessageType = "TEXT" | "TEMPLATE" | "IMAGE" | "AUDIO" | "VIDEO" | "DOCUMENT" | "OTHER";
export type MessageStatus = "PENDING" | "SENT" | "DELIVERED" | "READ" | "FAILED" | "RECEIVED";

export type ConversationSummary = {
  id: string;
  contactName: string | null;
  contactPhone: string;
  lead: LeadRef | null;
  /** Responsável: quem respondeu primeiro ou quem o administrador escolheu. Com lead, é também o responsável por ele. */
  assignee: UserRef | null;
  status: ConversationStatus;
  lastMessagePreview: string | null;
  lastMessageAt: string | null;
  unreadCount: number;
  canSendFreeText: boolean;
};

/** Pessoa da equipe com a conversa aberta na tela. */
export type ConversationViewer = { id: string; name: string; typing: boolean };

/** version cresce a cada mudança: entre duas listas, vale a de versão maior. */
export type ConversationViewers = { conversationId: string; version: number; viewers: ConversationViewer[] };

export type Message = {
  id: string;
  conversationId: string;
  direction: MessageDirection;
  type: MessageType;
  body: string | null;
  status: MessageStatus;
  errorMessage: string | null;
  sentBy: UserRef | null;
  occurredAt: string;
};

export type SendMessageRequest = {
  type: "TEXT" | "TEMPLATE";
  body?: string;
  templateName?: string;
  languageCode?: string;
};

// Notificações
export type NotificationType =
  | "LEAD_CREATED"
  | "LEAD_ASSIGNED"
  | "FOLLOW_UP_DUE"
  | "CONVERSATION_STARTED"
  | "CONVERSATION_ASSIGNED"
  | "MESSAGE_FAILED"
  | "DEAL_WON"
  | "PAYMENT_FAILED"
  | "MEMBER_LEFT";

/** O texto é montado na tela a partir do tipo; os ids dizem o que a notificação abre. */
export type AppNotification = {
  id: string;
  type: NotificationType;
  /** De quem ou do que se trata: nome do lead ou da pessoa, título da tarefa. */
  subject: string | null;
  /** Complemento: prévia da mensagem, título da oportunidade. */
  detail: string | null;
  amount: number | null;
  leadId: string | null;
  dealId: string | null;
  followUpId: string | null;
  conversationId: string | null;
  /** Quando o fato aconteceu; numa tarefa, o prazo. */
  occurredAt: string;
  read: boolean;
};

export type UnreadNotifications = { unread: number };

// Busca global
export type LeadMatch = Pick<Lead, "id" | "name" | "phone" | "email" | "status">;
export type ConversationMatch = Pick<
  ConversationSummary,
  "id" | "contactName" | "contactPhone" | "lastMessagePreview" | "lastMessageAt"
>;
export type DealMatch = Pick<Deal, "id" | "title" | "value" | "lead"> & { stageName: string; stageType: StageType };

/** Até 5 resultados de cada tipo, só do que o perfil da pessoa já vê nas telas. */
export type SearchResponse = {
  leads: LeadMatch[];
  conversations: ConversationMatch[];
  deals: DealMatch[];
};

// Dashboard
export type StageMetric = {
  stageId: string;
  stageName: string;
  type: StageType;
  position: number;
  count: number;
  value: number;
};

/** Os três primeiros campos são nulos na linha do que não tem responsável ou é de quem saiu da equipe. */
export type TeamMemberMetric = {
  userId: string | null;
  name: string | null;
  role: Role | null;
  jobTitle: string | null;
  /** Leads novos no período. */
  leads: number;
  openDeals: number;
  wonDeals: number;
  wonValue: number;
  pendingFollowUps: number;
  overdueFollowUps: number;
};

export type DashboardResponse = {
  /** Período dos leads novos e dos fechamentos. Nulo é todo o histórico. */
  days: number | null;
  totalLeads: number;
  newLeads: number;
  openDeals: number;
  pipelineValue: number;
  wonDeals: number;
  wonValue: number;
  lostDeals: number;
  conversionRate: number;
  followUpsToday: number;
  followUpsOverdue: number;
  dealsByStage: StageMetric[];
  /** Do maior valor ganho para o menor. */
  team: TeamMemberMetric[];
  /** Não é afetado pelo filtro de interesse (é a comparação entre eles). */
  byInterest: InterestMetric[];
};

export type InterestMetric = {
  /** Nulo na linha "Sem interesse". */
  interestId: string | null;
  name: string | null;
  active: boolean;
  leads: number;
  wonDeals: number;
  wonValue: number;
};

// Pós-venda
export type InteractionType = "MEETING" | "CALL" | "WHATSAPP" | "EMAIL" | "NOTE" | "SUPPORT";

export type TimelineEntry = {
  id: string;
  /** INTERACTION = registrado pela equipe; WHATSAPP = mensagem de conversa vinculada ao lead. */
  source: "INTERACTION" | "WHATSAPP";
  type: InteractionType | null;
  direction: MessageDirection | null;
  messageType: MessageType | null;
  summary: string | null;
  occurredAt: string;
  author: UserRef | null;
};

export type InteractionRequest = {
  type: InteractionType;
  summary: string;
  occurredAt?: string | null;
};

export type CustomerSort = "LAST_CONTACT" | "NAME" | "CUSTOMER_SINCE" | "NEXT_TASK";

export type NextTask = {
  id: string;
  title: string;
  kind: FollowUpKind;
  dueAt: string;
  overdue: boolean;
};

export type CustomerSummary = {
  id: string;
  name: string;
  phone: string | null;
  email: string | null;
  interest: CatalogRef | null;
  owner: UserRef | null;
  clientType: ClientType | null;
  estimatedValue: number | null;
  customerSince: string | null;
  wonValue: number;
  lastContactAt: string | null;
  daysWithoutContact: number;
  nextTask: NextTask | null;
  pendingTasks: number;
  overdueTasks: number;
};

export type UpcomingTask = {
  id: string;
  title: string;
  kind: FollowUpKind;
  dueAt: string;
  overdue: boolean;
  lead: LeadRef;
  assignee: UserRef;
};

export type RetentionSummary = {
  totalCustomers: number;
  withoutContact: number;
  inactiveDays: number;
  overdueTasks: number;
  dueSoonTasks: number;
  dueSoonDays: number;
  upcoming: UpcomingTask[];
};

// Cobrança
export type SubscriptionResponse = {
  status: SubscriptionStatus;
  seatLimit: number;
  seatsUsed: number;
  currentPeriodEnd: string | null;
  hasBillingAccount: boolean;
};

export type RedirectResponse = { url: string };

// Configurações
export type WhatsAppChannel = {
  phoneNumberId: string;
  displayPhoneNumber: string | null;
  businessAccountId: string | null;
  active: boolean;
  hasAccessToken: boolean;
};

export type WhatsAppChannelRequest = {
  phoneNumberId: string;
  displayPhoneNumber?: string | null;
  businessAccountId?: string | null;
  accessToken?: string | null;
  active?: boolean;
};

export type SiteForm = {
  domains: string[];
  active: boolean;
  /** Endereço que recebe os envios, com a chave da empresa. Vai no código do formulário. */
  submitUrl: string;
};

export type SiteFormRequest = { domains: string[]; active: boolean };
