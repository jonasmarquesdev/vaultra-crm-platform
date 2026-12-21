package com.vaultra.crm.user;

import com.vaultra.crm.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Identidade de uma pessoa: nome, e-mail e senha, os mesmos em todas as empresas em que ela está. O que muda de uma
 * empresa para outra (perfil, situação) fica em {@link Membership}.
 * <p>
 * Sem setters de propósito: nenhuma empresa pode alterar a identidade (o banco também recusa, migration V8).
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false, updatable = false, length = 120)
    private String name;

    /** Único em toda a plataforma: o login não precisa informar a empresa. */
    @Column(nullable = false, updatable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, updatable = false, length = 100)
    private String passwordHash;

    protected User() {
    }

    public User(String name, String email, String passwordHash) {
        this.name = name;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }
}
