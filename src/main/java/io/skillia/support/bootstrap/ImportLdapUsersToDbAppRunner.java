package io.skillia.support.bootstrap;

import io.skillia.service.ldap.LdapSynchronizationService;
import org.slf4j.Logger;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Runs on application startup to import users and departments from LDAP
 */
@Order(1)
@Component
public class ImportLdapUsersToDbAppRunner implements ApplicationRunner {

    private static final Logger log = org.slf4j.LoggerFactory.getLogger(ImportLdapUsersToDbAppRunner.class);

    private final LdapSynchronizationService ldapService;

    public ImportLdapUsersToDbAppRunner(LdapSynchronizationService ldapService) {
        this.ldapService = ldapService;
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Running database initialization from LDAP");
        ldapService.loadUsersAndDepartmentsWithLdap();
    }
}
