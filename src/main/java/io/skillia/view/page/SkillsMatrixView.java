package io.skillia.view.page;

import com.vaadin.flow.component.ItemLabelGenerator;
import com.vaadin.flow.component.combobox.MultiSelectComboBox;
import com.vaadin.flow.component.grid.Grid;
import com.vaadin.flow.component.grid.GridVariant;
import com.vaadin.flow.component.grid.HeaderRow;
import com.vaadin.flow.component.grid.dataview.GridListDataView;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.orderedlayout.VerticalLayout;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouteParameters;
import com.vaadin.flow.router.RouterLink;
import io.skillia.dto.main.PersonWithSkillsDto;
import io.skillia.dto.main.SkillTagDto;
import io.skillia.service.PersonSkillService;
import io.skillia.service.SkillService;
import io.skillia.view.components.MainLayout;
import io.skillia.view.components.skillmatrix.FilterManager;
import io.skillia.view.utils.ViewUtils;
import jakarta.annotation.security.PermitAll;
import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Stream;


@PermitAll
@Route(layout = MainLayout.class, value = "skillsmatrix")
@PageTitle("Skills matrix")
public class SkillsMatrixView extends VerticalLayout {

    private final PersonSkillService personSkillService;
    private final SkillService skillService;

    public SkillsMatrixView(
        PersonSkillService personSkillService,
        SkillService skillService
    ) {
        this.personSkillService = personSkillService;
        this.skillService = skillService;
        //
        createUi();
    }

    private void createUi() {
        setSizeFull();
        var personSkillGrid = new Grid<>(PersonWithSkillsDto.class, false);
        personSkillGrid.addThemeVariants(GridVariant.LUMO_WRAP_CELL_CONTENT);
        personSkillGrid.addThemeName("my-grid-spacing-theme");
        Grid.Column<PersonWithSkillsDto> personColumn = personSkillGrid.addColumn(createPersonRenderer())
            .setHeader("Person")
            .setKey("person")
            .setFlexGrow(1);
        Grid.Column<PersonWithSkillsDto> skillsColumn = personSkillGrid.addColumn(
                ViewUtils.skillLevelIndicatorRendererForPersonWithSkills())
            .setHeader("Skills")
            .setKey("skills")
            .setFlexGrow(2);
        HeaderRow headerRow = personSkillGrid.appendHeaderRow();
        personSkillGrid.getHeaderRows().clear();

        List<PersonWithSkillsDto> personSkillAll = personSkillService.getAllPersonSkill();
        personSkillGrid.setItems(personSkillAll);

        GridListDataView<PersonWithSkillsDto> listDataView = personSkillGrid.getListDataView();

        // Filter system for the whole grid
        FilterManager filterManager = new FilterManager(listDataView);

        // Create a filter for the person column
        TextField personSearchTextField = createPersonSearchTextField(filterManager);
        MultiSelectComboBox<String> departmentSelectBoxFilter = createDepartmentSelectBoxFilter(
            listDataView.getItems(), filterManager);
        MultiSelectComboBox<String> jobTitleSelectBoxFilter = createJobTitleSelectBoxFilter(
            listDataView.getItems(), filterManager);
        headerRow.getCell(personColumn).setComponent(new VerticalLayout(
            personSearchTextField, jobTitleSelectBoxFilter, departmentSelectBoxFilter));

        // Create a filter for the skill column
        TextField skillSearchTextField = createSkillSearcTextField(filterManager);
        MultiSelectComboBox<SkillTagDto> tagSelectorFilter = ViewUtils.createMultiSelectComboBoxFilter(
            skillService::getAllSkillTagInUse, SkillTagDto::getName, "Tags");
        tagSelectorFilter.addValueChangeListener(e -> {
            var selectedTags = e.getValue();
            List<String> valuesList = selectedTags.stream()
                .map(SkillTagDto::getName)
                .toList();
            filterManager.setTagFilter(valuesList);
            filterManager.applyFilters();
        });
        headerRow.getCell(skillsColumn).setComponent(new VerticalLayout(skillSearchTextField, tagSelectorFilter));

        add(personSkillGrid);
    }

    private static MultiSelectComboBox<String> createDepartmentSelectBoxFilter(
        Stream<PersonWithSkillsDto> items, FilterManager filterManager
    ) {
        Supplier<List<String>> valueProvider = () -> items
            .map(personWithSkillsDto -> personWithSkillsDto.getPerson().getDepartment())
            .distinct()
            .toList();
        ItemLabelGenerator<String> itemLabelGenerator = item -> item;
        var selector = ViewUtils.createMultiSelectComboBoxFilter(
            valueProvider,
            itemLabelGenerator,
            "Department"
        );
        selector.addValueChangeListener(e -> {
            var selectedValues = e.getValue();
            filterManager.setDepartmentListFilter(selectedValues);
            filterManager.applyFilters();
        });
        return selector;
    }

    private static MultiSelectComboBox<String> createJobTitleSelectBoxFilter(
        Stream<PersonWithSkillsDto> items, FilterManager filterManager
    ) {
        Supplier<List<String>> valueProvider = () -> items
            .map(personWithSkillsDto -> personWithSkillsDto.getPerson().getTitle())
            .distinct()
            .toList();
        ItemLabelGenerator<String> itemLabelGenerator = item -> item;
        var selector = ViewUtils.createMultiSelectComboBoxFilter(
            valueProvider,
            itemLabelGenerator,
            "Job title"
        );
        selector.addValueChangeListener(e -> {
            var selectedValues = e.getValue();
            filterManager.setJobTitleListFilter(selectedValues);
            filterManager.applyFilters();
        });
        return selector;
    }

    private static TextField createSkillSearcTextField(FilterManager filterManager) {
        TextField skillSearchTextField = ViewUtils.createFilterTextField("Name", filterValue -> {
            filterManager.setSkillsFilter(filterValue);
            filterManager.applyFilters();
        });
        skillSearchTextField.setTooltipText("Find people by skill name or level");
        skillSearchTextField.setId("skill-name-text-field");
        return skillSearchTextField;
    }

    private static TextField createPersonSearchTextField(FilterManager filterManager) {
        TextField personSearchTextField = ViewUtils.createFilterTextField("Name", filterValue -> {
            filterManager.setPersonContactFilter(filterValue);
            filterManager.applyFilters();
        });
        personSearchTextField.setTooltipText("Find people by name, username or email");
        personSearchTextField.setId("person-name-text-field");
        return personSearchTextField;
    }

    private static ComponentRenderer<Div, PersonWithSkillsDto> createPersonRenderer() {
        return new ComponentRenderer<>(personWithSkillsDto -> {
            var person = personWithSkillsDto.getPerson();

            String name = StringUtils.isBlank(person.getFullName())
                ? person.getUsername() : person.getFullName();
            RouterLink profileLink = new RouterLink(
                name,
                UserProfileView.class,
                new RouteParameters(UserProfileView.USERNAME_PATH_PARAMETER, person.getUsername())
            );
            var fullNameDiv = new Div(profileLink);
            fullNameDiv.getStyle()
                .set("font-size", "var(--lumo-font-size-m)")
                .set("font-weight", "600")
                .set("color", "var(--lumo-header-text-color)");

            var details = new Div(new Div(person.getTitle()), new Div(person.getDepartment()));
            details.getStyle()
                .set("font-size", "var(--lumo-font-size-s)")
                .set("color", "var(--lumo-secondary-text-color)");
            return new Div(fullNameDiv, details);
        });
    }

}
