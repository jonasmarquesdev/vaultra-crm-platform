package com.vaultra.crm.messaging;

public final class MessageEnums {

    private MessageEnums() {
    }

    public enum ConversationStatus {
        OPEN,
        CLOSED
    }

    public enum MessageDirection {
        INBOUND,
        OUTBOUND
    }

    public enum MessageType {
        TEXT,
        TEMPLATE,
        IMAGE,
        AUDIO,
        VIDEO,
        DOCUMENT,
        OTHER;

        public static MessageType fromWhatsApp(String type) {
            if (type == null) {
                return OTHER;
            }
            return switch (type) {
                case "text" -> TEXT;
                case "image", "sticker" -> IMAGE;
                case "audio" -> AUDIO;
                case "video" -> VIDEO;
                case "document" -> DOCUMENT;
                default -> OTHER;
            };
        }
    }

    /** Ciclo de vida de entrega: as mensagens enviadas são atualizadas pelos status recebidos no webhook. */
    public enum MessageStatus {
        PENDING,
        SENT,
        DELIVERED,
        READ,
        FAILED,
        RECEIVED;

        public static MessageStatus fromWhatsApp(String status) {
            return switch (status == null ? "" : status) {
                case "sent" -> SENT;
                case "delivered" -> DELIVERED;
                case "read" -> READ;
                case "failed" -> FAILED;
                default -> PENDING;
            };
        }

        /** Status chegam fora de ordem; nunca regredir (ex.: "delivered" depois de "read"). */
        public boolean canTransitionTo(MessageStatus next) {
            if (this == FAILED || this == RECEIVED) {
                return false;
            }
            return next == FAILED || next.ordinal() > ordinal();
        }
    }
}
