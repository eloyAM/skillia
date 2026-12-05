package io.skillia.ldap.properties;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "ldap")
@Validated
public record LdapProperties(
    // Main attributes
    @NotBlank
    String passwordAttribute,
    @NotBlank
    String usernameAttribute,
    @NotBlank
    String departmentAttribute,
    @NotBlank
    String fullNameAttribute,
    // User & group/roles search settings
    @NotBlank
    String userObjectClass,
    @NotBlank
    String userDnPatterns,
    @NotBlank
    String userSearchBase,
    @NotBlank
    String userLoginFilter,
    @NotBlank
    String groupSearchBase,
    @NotBlank
    String groupSearchFilter,
    @NotBlank
    String groupRoleAttribute) {
}
