package com.vaultra.crm.user;

import com.vaultra.crm.common.web.UserRef;
import com.vaultra.crm.security.AuthenticatedUser;
import com.vaultra.crm.user.TeamDtos.AddedMemberResponse;
import com.vaultra.crm.user.TeamDtos.CreateMemberRequest;
import com.vaultra.crm.user.TeamDtos.MemberResponse;
import com.vaultra.crm.user.TeamDtos.UpdateMemberRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/team")
public class TeamController {

    private final TeamService teamService;

    public TeamController(TeamService teamService) {
        this.teamService = teamService;
    }

    /** Lista resumida (id e nome) para selects de responsável; disponível para todos os perfis. */
    @GetMapping("/options")
    public List<UserRef> options(AuthenticatedUser user) {
        return teamService.list(user).stream()
                .filter(MemberResponse::active)
                .map(member -> new UserRef(member.id(), member.name()))
                .toList();
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public List<MemberResponse> list(AuthenticatedUser user) {
        return teamService.list(user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public AddedMemberResponse create(AuthenticatedUser user, @Valid @RequestBody CreateMemberRequest request) {
        return teamService.create(user, request);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN_EMPRESA')")
    public MemberResponse update(AuthenticatedUser user, @PathVariable UUID id,
                                 @Valid @RequestBody UpdateMemberRequest request) {
        return teamService.update(user, id, request);
    }
}
