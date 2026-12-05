package io.skillia.view.components.skillmatrix;

import com.vaadin.flow.component.grid.dataview.GridListDataView;
import io.skillia.dto.main.PersonDto;
import io.skillia.dto.main.PersonWithSkillsDto;
import io.skillia.dto.main.SkillTagDto;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

public final class FilterManager {
    private final Map<
        BiPredicate<PersonWithSkillsDto, String>,
        Optional<String>> filterMap;
    private final GridListDataView<PersonWithSkillsDto> listDataView;

    public FilterManager(GridListDataView<PersonWithSkillsDto> listDataView) {
        this.listDataView = listDataView;
        // Can't be an immutable map as we use the 'put' method
        filterMap = new HashMap<>(5);
        unsetFilter(PersonPredicate.personContactPredicate);
        unsetFilter(PersonPredicate.departmentListPredicate);
        unsetFilter(PersonPredicate.jobTitleListPredicate);
        unsetFilter(SkillsPredicate::testSkillNameOrLevel);
        unsetFilter(SkillsPredicate::testSkillTagNames);
    }

    public void applyFilters() {
        listDataView.setFilter(personWithSkillsDto ->
            filterMap.entrySet().stream()
                .filter(entry -> entry.getValue().isPresent())
                .allMatch(entry -> {
                    var predicate = entry.getKey();
                    String filterValue = entry.getValue().get();
                    return predicate.test(personWithSkillsDto, filterValue);
                }));
    }

    public void unsetFilter(BiPredicate<PersonWithSkillsDto, String> predicateFilter) {
        filterMap.put(predicateFilter, Optional.empty());
    }

    public void setSkillsFilter(String filterValue) {
        filterMap.put(SkillsPredicate::testSkillNameOrLevel, Optional.ofNullable(filterValue));
    }

    public void setPersonContactFilter(String filterValue) {
        filterMap.put(PersonPredicate.personContactPredicate, Optional.ofNullable(filterValue));
    }

    public void setTagFilter(List<String> filterValues) {
        filterMap.put(SkillsPredicate::testSkillTagNames, Optional.of(String.join(";", filterValues)));
    }

    public void setDepartmentListFilter(Collection<String> filterValues) {
        String joinedValues = String.join(";", filterValues);
        filterMap.put(PersonPredicate.departmentListPredicate, Optional.of(joinedValues));
    }

    public void setJobTitleListFilter(Collection<String> filterValues) {
        String joinedValues = String.join(";", filterValues);
        filterMap.put(PersonPredicate.jobTitleListPredicate, Optional.of(joinedValues));
    }

    private static final class SkillsPredicate
        implements BiPredicate<PersonWithSkillsDto, String> {
        @Override
        public boolean test(PersonWithSkillsDto person, String filterValue) {
            return testSkillNameOrLevel(person, filterValue);
        }

        public static boolean testSkillNameOrLevel(PersonWithSkillsDto person, String filterValue) {
            return person.getSkills().stream()
                .map(acquiredSkillDto -> acquiredSkillDto.getSkill().getName()
                    + acquiredSkillDto.getLevel())
                .anyMatch(skillStr -> StringUtils.containsIgnoreCase(skillStr, filterValue));
        }

        public static boolean testSkillTagNames(PersonWithSkillsDto person, String joinedValues) {
            if (joinedValues == null || joinedValues.isBlank()) {
                return true;
            }
            var filterValues = Arrays.stream(joinedValues.split(";")).collect(Collectors.toSet());
            var flattenTagNames = person.getSkills().stream()
                .flatMap(acquiredSkillDto -> acquiredSkillDto.getSkill().getTags().stream())
                .map(SkillTagDto::getName)
                .collect(Collectors.toSet());
            return flattenTagNames.containsAll(filterValues);
        }
    }

    private static final class PersonPredicate {
        static final BiPredicate<PersonWithSkillsDto, String> personContactPredicate =
            (personWithSkillsDto, filterValue) -> {
                if (filterValue == null || filterValue.isEmpty()) {
                    return true;
                }
                // Allow any department from the filter "list"
                PersonDto person = personWithSkillsDto.getPerson();
                return StringUtils.containsIgnoreCase(person.getFullName(), filterValue)
                    || StringUtils.containsIgnoreCase(person.getUsername(), filterValue)
                    || StringUtils.containsIgnoreCase(person.getEmail(), filterValue);
            };
        static final BiPredicate<PersonWithSkillsDto, String> departmentListPredicate =
            (personWithSkillsDto, filterValue) -> {
                if (filterValue == null || filterValue.isEmpty()) {
                    return true;
                }
                // Allow any department from the filter "list"
                return StringUtils.containsIgnoreCase(filterValue,
                    personWithSkillsDto.getPerson().getDepartment());
            };
        static final BiPredicate<PersonWithSkillsDto, String> jobTitleListPredicate =
            (personWithSkillsDto, filterValue) -> {
                if (filterValue == null || filterValue.isEmpty()) {
                    return true;
                }
                // Allow any job title from the filter "list"
                return StringUtils.containsIgnoreCase(filterValue,
                    personWithSkillsDto.getPerson().getTitle());
            };
    }
}
