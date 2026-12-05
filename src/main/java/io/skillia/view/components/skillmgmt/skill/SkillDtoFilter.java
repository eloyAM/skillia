package io.skillia.view.components.skillmgmt.skill;

import io.skillia.dto.main.SkillDto;
import io.skillia.dto.main.SkillTagDto;
import lombok.Setter;
import org.apache.commons.lang3.StringUtils;

import java.util.Set;

@Setter
class SkillDtoFilter {
    private String text;    // Name or description
    private Set<SkillTagDto> tags;

    public boolean test(SkillDto skillDto) {
        return (matches(skillDto.getName(), text) || matches(skillDto.getDescription(), text))
            && containsAllSelectedTags(skillDto);
    }

    private boolean containsAllSelectedTags(SkillDto skillDto) {
        return tags == null
            || (skillDto.getTags() != null && skillDto.getTags().containsAll(tags));
    }

    private static boolean matches(String value, String searchTerm) {
        return StringUtils.isBlank(searchTerm)
            || (value != null && value.toLowerCase().contains(searchTerm.toLowerCase()));
    }
}
