package io.skillia.view.components.skillmgmt.group;

import com.vaadin.flow.component.grid.dataview.GridListDataView;
import io.skillia.dto.main.SkillGroupDto;
import org.apache.commons.lang3.StringUtils;

class SkillGroupFilter {
    private final GridListDataView<SkillGroupDto> dataView;
    private String skillName;
    private String groupNameOrDescription;

    public SkillGroupFilter(GridListDataView<SkillGroupDto> dataView) {
        this.dataView = dataView;
        this.dataView.addFilter(this::test);
    }

    public void setSkillName(String skillName) {
        this.skillName = skillName;
        dataView.refreshAll();
    }

    public void setGroupNameOrDescription(String searchTerm) {
        this.groupNameOrDescription = searchTerm;
        dataView.refreshAll();
    }

    private boolean test(SkillGroupDto group) {
        return (matches(group.getName(), groupNameOrDescription)
            || matches(group.getDescription(), groupNameOrDescription)
        ) && matchesGroupSkills(group);
    }

    private boolean matchesGroupSkills(SkillGroupDto group) {
        return StringUtils.isBlank(skillName)
            || group.getSkills().stream().anyMatch(skill -> matches(skill.getName(), skillName));
    }

    private static boolean matches(String value, String searchTerm) {
        return StringUtils.isBlank(searchTerm)
            || (value != null && value.toLowerCase().contains(searchTerm.toLowerCase()));
    }

}
