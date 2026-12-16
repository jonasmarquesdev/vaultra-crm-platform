import type {
  ClientType,
  LeadSource,
  LeadStatus,
  LeadTimeframe,
  MessageStatus,
  Role,
  StageType,
  SubscriptionStatus,
} from "@/types/api";

export const roleLabels: Record<Role, string> = {
  ADMIN_EMPRESA: "Administrador",
  VENDEDOR: "Vendedor",
  ATENDENTE: "Atendente",
};

export const leadStatusLabels: Record<LeadStatus, string> = {
  NEW: "Novo",
  CONTACTED: "Em contato",
  QUALIFIED: "Qualificado",
  UNQUALIFIED: "Desqualificado",
  CUSTOMER: "Cliente",
};

export const leadSourceLabels: Record<LeadSource, string> = {
  WHATSAPP: "WhatsApp",
  WEBSITE: "Site",
  REFERRAL: "Indicação",
  SOCIAL_MEDIA: "Redes sociais",
  EVENT: "Evento",
  OTHER: "Outro",
};

export const stageTypeLabels: Record<StageType, string> = {
  OPEN: "Em andamento",
  WON: "Ganho",
  LOST: "Perdido",
};

export const subscriptionStatusLabels: Record<SubscriptionStatus, string> = {
  INCOMPLETE: "Aguardando ativação",
  ACTIVE: "Ativa",
  PAST_DUE: "Pagamento pendente",
  CANCELED: "Cancelada",
};

export const messageStatusLabels: Record<MessageStatus, string> = {
  PENDING: "Enviando",
  SENT: "Enviada",
  DELIVERED: "Entregue",
  READ: "Lida",
  FAILED: "Falhou",
  RECEIVED: "Recebida",
};

export const clientTypeLabels: Record<ClientType, string> = {
  PF: "Pessoa física",
  PJ: "Pessoa jurídica",
};

export const leadTimeframeLabels: Record<LeadTimeframe, string> = {
  IMMEDIATE: "Imediato",
  UP_TO_3_MONTHS: "Até 3 meses",
  UP_TO_12_MONTHS: "Até 12 meses",
  NO_RUSH: "Sem pressa",
};

export const leadStatuses = Object.keys(leadStatusLabels) as LeadStatus[];
export const leadSources = Object.keys(leadSourceLabels) as LeadSource[];
export const roles = Object.keys(roleLabels) as Role[];
export const clientTypes = Object.keys(clientTypeLabels) as ClientType[];
export const leadTimeframes = Object.keys(leadTimeframeLabels) as LeadTimeframe[];
