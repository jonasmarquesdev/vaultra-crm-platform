package com.vaultra.crm.messaging.whatsapp;

import com.vaultra.crm.common.exception.BusinessException;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.security.SecretCipher;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Configuração do número de WhatsApp da empresa (somente administrador). O token nunca é devolvido pela API.
 */
@RestController
@RequestMapping("/api/settings/whatsapp")
@PreAuthorize("hasRole('ADMIN_EMPRESA')")
public class WhatsAppSettingsController {

    private final WhatsAppChannelRepository channelRepository;
    private final SecretCipher secretCipher;

    public WhatsAppSettingsController(WhatsAppChannelRepository channelRepository, SecretCipher secretCipher) {
        this.channelRepository = channelRepository;
        this.secretCipher = secretCipher;
    }

    @GetMapping
    public ResponseEntity<ChannelResponse> get(AuthenticatedUser user) {
        return channelRepository.findByTenantId(user.tenantId())
                .map(ChannelResponse::of)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Transactional
    public ChannelResponse save(AuthenticatedUser user, @Valid @RequestBody ChannelRequest request) {
        if (channelRepository.existsByPhoneNumberIdAndTenantIdNot(request.phoneNumberId(), user.tenantId())) {
            throw new BusinessException("PHONE_NUMBER_IN_USE", "Este número já está vinculado a outra empresa",
                    HttpStatus.CONFLICT);
        }
        WhatsAppChannel channel = channelRepository.findByTenantId(user.tenantId())
                .orElseGet(() -> new WhatsAppChannel(user.tenantId()));
        channel.setPhoneNumberId(request.phoneNumberId().trim());
        channel.setDisplayPhoneNumber(request.displayPhoneNumber());
        channel.setBusinessAccountId(request.businessAccountId());
        if (request.accessToken() != null && !request.accessToken().isBlank()) {
            channel.setAccessTokenEncrypted(secretCipher.encrypt(request.accessToken().trim()));
        } else if (channel.getAccessTokenEncrypted() == null) {
            throw new BusinessException("ACCESS_TOKEN_REQUIRED", "Informe o access token do WhatsApp");
        }
        channel.setActive(request.active() == null || request.active());
        return ChannelResponse.of(channelRepository.save(channel));
    }

    public record ChannelRequest(
            @NotBlank @Size(max = 40) String phoneNumberId,
            @Size(max = 32) String displayPhoneNumber,
            @Size(max = 40) String businessAccountId,
            /** Opcional na edição: em branco mantém o token atual. */
            @Size(max = 1024) String accessToken,
            Boolean active
    ) {
    }

    public record ChannelResponse(String phoneNumberId, String displayPhoneNumber, String businessAccountId,
                                  boolean active, boolean hasAccessToken) {

        static ChannelResponse of(WhatsAppChannel channel) {
            return new ChannelResponse(channel.getPhoneNumberId(), channel.getDisplayPhoneNumber(),
                    channel.getBusinessAccountId(), channel.isActive(), channel.getAccessTokenEncrypted() != null);
        }
    }
}
