package io.skillia.support.bootstrap.demo;

import io.skillia.persistence.repo.PersonSkillRepo;
import io.skillia.service.DepartmentService;
import io.skillia.service.PersonService;
import io.skillia.service.SkillService;
import io.skillia.support.bootstrap.ImportLdapUsersToDbAppRunner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Meant to be executed after the {@link ImportLdapUsersToDbAppRunner}
 */
@Order(2)
@Component
@ConditionalOnProperty(name = "initialization.create-sample-data", havingValue = "true")
public class DemoDataDbInitAppRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataDbInitAppRunner.class);

    private final DemoDataDbInit demoDataDbInitializer;

    public DemoDataDbInitAppRunner(
        PersonService personService,
        SkillService skillService,
        PersonSkillRepo personSkillRepo,
        DepartmentService departmentService
    ) {
        this.demoDataDbInitializer = new DemoDataDbInit(
            personService, skillService, personSkillRepo, departmentService
        );
    }

    @Override
    public void run(ApplicationArguments args) {
        log.info("Starting demo data initialization");
        demoDataDbInitializer.run();
    }
}
