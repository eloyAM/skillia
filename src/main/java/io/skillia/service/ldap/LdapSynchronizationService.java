package io.skillia.service.ldap;

import io.skillia.dto.main.DepartmentDto;
import io.skillia.dto.main.PersonDto;
import io.skillia.ldap.client.LdapClient;
import io.skillia.service.DepartmentService;
import io.skillia.service.PersonService;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Service
public class LdapSynchronizationService {

    private static final Logger log = LoggerFactory.getLogger(LdapSynchronizationService.class);

    private final LdapClient ldapClient;
    private final PersonService personService;
    private final DepartmentService departmentService;

    public LdapSynchronizationService(
        LdapClient ldapClient,
        PersonService personService,
        DepartmentService departmentService
    ) {
        this.ldapClient = ldapClient;
        this.personService = personService;
        this.departmentService = departmentService;
    }

    public void loadUsersAndDepartmentsWithLdap() {
        log.info("Loading users from LDAP");
        List<PersonDto> ldapUsers = ldapClient.findAllUsers();
        log.info("Found {} users from LDAP, proceeding to save them on the users database: {}",
            ldapUsers.size(),
            ldapUsers.stream().map(PersonDto::getUsername).toList());
        // Straightforward users save as we already have the username, which is the PK
        personService.savePerson(ldapUsers);
        log.info("The users database has been saved successfully initialized");

        log.info("Loading departments from the users database");
        List<String> departmentNames = personService.findDistinctDepartments();
        log.info("Found a total of {} departments: {}", departmentNames.size(),
            joinStrings(departmentNames.stream()));
        // Save non existing departments
        List<DepartmentDto> savedDepartments = departmentNames.stream()
            .filter(Predicate.not(StringUtils::isBlank))
            .map(departmentService::saveByNameIfDoesntExist)
            .filter(Objects::nonNull)
            .toList();
        log.info("A total of {} previously non-existing departments were added: {}", savedDepartments.size(),
            joinStrings(savedDepartments.stream().map(DepartmentDto::getName)));
    }

    private static String joinStrings(Stream<String> strings) {
        return strings
            .map(s -> "\"" + s + "\"")
            .collect(Collectors.joining(", ", "[", "]"));
    }
}

