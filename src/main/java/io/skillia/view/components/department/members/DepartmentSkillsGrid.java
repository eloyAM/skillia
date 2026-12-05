package io.skillia.view.components.department.members;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.orderedlayout.HorizontalLayout;
import com.vaadin.flow.component.treegrid.TreeGrid;
import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;
import com.vaadin.flow.theme.lumo.LumoUtility;
import io.skillia.dto.main.*;
import io.skillia.service.PersonSkillService;
import io.skillia.view.components.SkillLevelSelector;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

class DepartmentSkillsGrid extends TreeGrid<DepartmentSkillRowData> {

    private final PersonSkillService personSkillService;
    private final NameFilter nameFilter = new NameFilter();

    private DepartmentDto department;
    private Map<String, List<AcquiredSkillDto>> acquiredSkillsByPerson;
    private List<DepartmentSkillRowData> rootItems;

    public DepartmentSkillsGrid(DepartmentDto department, PersonSkillService personSkillService, List<PersonWithSkillsDto> departmentPeopleSkills) {
        this.personSkillService = personSkillService;
        setDepartment(department, departmentPeopleSkills, false);

        setWidthFull();
        addThemeVariants(GridVariant.LUMO_WRAP_CELL_CONTENT);
        addClassNames("members-tree-grid");
        setMinWidth("500px");
        setMinHeight("400px");

        addComponentHierarchyColumn(row -> {
            String displayName = row.getDisplayName();
            Span nameSpan = new Span(displayName);
            Div result = new Div(nameSpan);
            switch (row.getKind()) {
                case PERSON -> {
                    nameSpan.addClassNames(LumoUtility.FontWeight.SEMIBOLD);
                    String desc = row.person().getTitle();
                    nameSpan.setTitle(desc == null ? displayName : (displayName + " - " + desc));
                    Div personInfo = new Div(row.person().getTitle());
                    personInfo.getStyle().setFontSize("var(--lumo-font-size-s)");
                    result.add(personInfo);
                }
                case SKILL_GROUP -> {
                    nameSpan.addClassNames(LumoUtility.TextColor.SECONDARY);
                    String desc = row.skillGroup().getDescription();
                    nameSpan.setTitle(desc == null ? displayName : (displayName + " - " + desc));
                }
                case SKILL -> {
                    nameSpan.addClassNames(LumoUtility.TextColor.PRIMARY, LumoUtility.FontWeight.SEMIBOLD);
                    String desc = row.skill().getDescription();
                    nameSpan.setTitle(desc == null ? displayName : (displayName + " - " + desc));
                }
                default -> {    // No action
                }
            }
            return result;
        })
            .setHeader("Name")
            .setFlexGrow(1);

        addComponentColumn(this::renderLevelSelector)
            .setHeader("Level")
            .setAutoWidth(true)
            .setFlexGrow(2);

        setAndExpandItems(departmentPeopleSkills);
    }

    private void setAndExpandItems(List<PersonWithSkillsDto> departmentPeopleSkills) {
        this.rootItems = departmentPeopleSkills.stream()
            .map(PersonWithSkillsDto::getPerson).map(DepartmentSkillRowData::new).toList();
        // Build hierarchy: person -> skill group -> skill
        TreeData<DepartmentSkillRowData> data = new TreeData<>();
        for (DepartmentSkillRowData personRow : rootItems) {
            data.addItem(null, personRow);
            for (SkillGroupDto group : department.getSkillGroups()) {
                DepartmentSkillRowData groupRow = new DepartmentSkillRowData(personRow.person(), group);
                data.addItem(personRow, groupRow);
                Set<SkillDto> skills = group.getSkills();
                if (skills != null) {
                    for (SkillDto skill : skills) {
                        data.addItem(groupRow, new DepartmentSkillRowData(personRow.person(), group, skill));
                    }
                }
            }
        }
        TreeDataProvider<DepartmentSkillRowData> provider = new TreeDataProvider<>(data);
        setDataProvider(provider);
        nameFilter.updateDataAndApply(data, provider);
        expandAll();
    }

    public HorizontalLayout createExpandCollapseButtons() {
        Button expandButton = new Button(
            VaadinIcon.ANGLE_DOUBLE_DOWN.create(), e -> expandAll());
        expandButton.setTooltipText("Expand all");
        expandButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        Button collapseButton = new Button(
            VaadinIcon.ANGLE_DOUBLE_UP.create(), e1 -> collapseAll());
        collapseButton.setTooltipText("Collapse all");
        collapseButton.addThemeVariants(ButtonVariant.LUMO_SMALL);
        return new HorizontalLayout(expandButton, collapseButton);
    }

    private Component renderLevelSelector(DepartmentSkillRowData row) {
        if (row.skill() != null) {
            SkillDto skill = row.skill();
            PersonDto person = row.person();
            List<AcquiredSkillDto> acquiredSkills = acquiredSkillsByPerson.get(person.getUsername());
            // Find the current level if a rating exists, 0 otherwise
            int currentLevel = acquiredSkills.stream()
                .filter(as -> as.getSkill().getId().equals(skill.getId()))
                .findFirst()
                .map(AcquiredSkillDto::getLevel)
                .orElse(0);

            boolean allowedToEdit = true;   // Permissions already checked when accessing the page
            return new SkillLevelSelector(currentLevel, skill.getId(),
                person.getUsername(), personSkillService, allowedToEdit);
        }
        return new Span();
    }

    public void expandAll() {
        if (rootItems != null && !rootItems.isEmpty()) {
            expandRecursively(rootItems, Integer.MAX_VALUE);
        }
    }

    public void collapseAll() {
        if (rootItems != null && !rootItems.isEmpty()) {
            collapseRecursively(rootItems, Integer.MAX_VALUE);
        }
    }

    public void setDepartment(DepartmentDto department, List<PersonWithSkillsDto> departmentPeopleSkills) {
        setDepartment(department, departmentPeopleSkills, true);
    }

    public void setDepartment(DepartmentDto department, List<PersonWithSkillsDto> departmentPeopleSkills, boolean doExpand) {
        this.department = department;
        this.acquiredSkillsByPerson = departmentPeopleSkills.stream()
            .collect(Collectors.toMap(p -> p.getPerson().getUsername(), PersonWithSkillsDto::getSkills));
        if (doExpand) {
            setAndExpandItems(departmentPeopleSkills);
        }
    }

    public void setFilterText(String text) {
        nameFilter.setFilterText(text);
        nameFilter.apply();
        expandAll();
    }

}
