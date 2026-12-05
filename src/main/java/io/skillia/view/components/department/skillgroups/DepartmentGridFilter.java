package io.skillia.view.components.department.skillgroups;

import com.vaadin.flow.component.grid.dataview.GridListDataView;
import io.skillia.dto.main.DepartmentDto;
import org.apache.commons.lang3.StringUtils;

// Filtering features
class DepartmentGridFilter {
    private final GridListDataView<DepartmentDto> gridListDataView;
    private String departmentName;
    private String skillGroupName;

    public DepartmentGridFilter(GridListDataView<DepartmentDto> gridListDataView) {
        this.gridListDataView = gridListDataView;
        this.gridListDataView.addFilter(this::test);
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
        gridListDataView.refreshAll();
    }

    public void setSkillGroupName(String skillGroupName) {
        this.skillGroupName = skillGroupName;
        gridListDataView.refreshAll();
    }

    private boolean test(DepartmentDto department) {
        return matches(department.getName(), this.departmentName)
            && matchesSkillGroupName(department);
    }

    private boolean matchesSkillGroupName(DepartmentDto department) {
        return StringUtils.isBlank(this.skillGroupName)
            || department.getSkillGroups().stream()
            .anyMatch(e -> matches(e.getName(), this.skillGroupName));
    }

    private static boolean matches(String value, String searchTerm) {
        return StringUtils.isBlank(searchTerm)
            || (value != null && value.toLowerCase().contains(searchTerm.toLowerCase()));
    }
}
