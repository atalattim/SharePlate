package com.shareplate.security;

import com.shareplate.entity.Role;
import com.shareplate.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class SharePlateUserDetails implements UserDetails {

    private final String id;
    private final String email;
    private final String passwordHash;
    private final String fullName;
    private final Role role;
    private final String organisation;
    private final String city;
    private final boolean enabled;

    public SharePlateUserDetails(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.passwordHash = user.getPasswordHash();
        this.fullName = user.getFullName();
        this.role = user.getRole();
        this.organisation = user.getOrganisation();
        this.city = user.getCity();
        this.enabled = user.isEnabled();
    }

    public String getId() { return id; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public String getOrganisation() { return organisation; }
    public String getCity() { return city; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return enabled; }
}
