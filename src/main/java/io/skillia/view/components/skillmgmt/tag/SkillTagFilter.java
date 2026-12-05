package io.skillia.view.components.skillmgmt.tag;

import com.vaadin.flow.component.grid.dataview.GridListDataView;
import io.skillia.dto.main.SkillTagDto;

class SkillTagFilter {
    private final GridListDataView<SkillTagDto> dataView;
    private String name;

    public SkillTagFilter(GridListDataView<SkillTagDto> dataView) {
        this.dataView = dataView;
        this.dataView.addFilter(this::test);
    }

    public void setName(String name) {
        this.name = name;
        dataView.refreshAll();
    }

    private boolean test(SkillTagDto skillTagDto) {
        return matches(skillTagDto.getName(), name);
    }

    private static boolean matches(String value, String searchTerm) {
        return searchTerm == null || searchTerm.isEmpty()
            || (value != null && value.toLowerCase().contains(searchTerm.toLowerCase()));
    }
}
