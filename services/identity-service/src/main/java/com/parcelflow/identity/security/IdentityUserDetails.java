package com.parcelflow.identity.security;

import java.util.Collection;
import java.util.List;

import com.parcelflow.identity.entity.IdentityRole;
import com.parcelflow.identity.entity.IdentityUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class IdentityUserDetails implements UserDetails {

    private final long id;
    private final String fullName;
    private final String email;
    private final String passwordHash;
    private final IdentityRole role;

    private IdentityUserDetails(IdentityUser user) {
        this.id = user.getId();
        this.fullName = user.getFullName();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.role = user.getRole();
    }

    public static IdentityUserDetails from(IdentityUser user) {
        return new IdentityUserDetails(user);
    }

    public long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public IdentityRole getRole() {
        return role;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
