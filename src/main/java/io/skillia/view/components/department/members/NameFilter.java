package io.skillia.view.components.department.members;

import com.vaadin.flow.data.provider.hierarchy.TreeData;
import com.vaadin.flow.data.provider.hierarchy.TreeDataProvider;

class NameFilter {
    private TreeData<DepartmentSkillRowData> treeData;
    private TreeDataProvider<DepartmentSkillRowData> treeDataProvider;
    private String filterText = "";

    void updateDataAndApply(TreeData<DepartmentSkillRowData> treeData, TreeDataProvider<DepartmentSkillRowData> treeDataProvider) {
        this.treeData = treeData;
        this.treeDataProvider = treeDataProvider;
        apply();
    }

    void setFilterText(String rawValue) {
        this.filterText = rawValue == null ? "" : rawValue.trim().toLowerCase();
    }

    private boolean hasNoFilter() {
        return filterText == null || filterText.isBlank();
    }

    void apply() {
        if (treeDataProvider == null) {
            return;
        }
        if (hasNoFilter()) {
            treeDataProvider.setFilter(null);
        } else {
            treeDataProvider.setFilter(this::matchesCurrentOrAnyParentOrChild);
        }
    }

    private boolean matchesCurrentOrAnyParentOrChild(DepartmentSkillRowData row) {
        return dataMatches(row)
            || anyParentMatches(row) || anyChildMatches(row);
    }

    private boolean dataMatches(DepartmentSkillRowData row) {
        return stringMatches(row.getDisplayName());
    }

    private boolean stringMatches(String value) {
        return hasNoFilter()
            || (value != null && value.toLowerCase().contains(filterText));
    }

    private boolean anyParentMatches(DepartmentSkillRowData row) {
        if (treeData == null) {
            return false;
        }
        DepartmentSkillRowData parent = treeData.getParent(row);
        while (parent != null) {
            if (dataMatches(parent)) {
                return true;
            }
            parent = treeData.getParent(parent);
        }
        return false;
    }

    private boolean anyChildMatches(DepartmentSkillRowData row) {
        if (treeData == null) {
            return false;
        }
        return treeData.getChildren(row).stream()
            .anyMatch(child -> dataMatches(child) || anyChildMatches(child));
    }
}
