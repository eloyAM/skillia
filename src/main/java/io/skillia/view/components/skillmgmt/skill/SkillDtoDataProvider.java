package io.skillia.view.components.skillmgmt.skill;

import com.vaadin.flow.data.provider.AbstractBackEndDataProvider;
import com.vaadin.flow.data.provider.Query;
import com.vaadin.flow.data.provider.QuerySortOrder;
import com.vaadin.flow.data.provider.SortDirection;
import io.skillia.dto.main.SkillDto;
import io.skillia.service.SkillService;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

class SkillDtoDataProvider extends AbstractBackEndDataProvider<SkillDto, SkillDtoFilter> {
    private final SkillService skillService;

    SkillDtoDataProvider(SkillService skillService) {
        this.skillService = skillService;
    }

    @Override
    protected Stream<SkillDto> fetchFromBackEnd(Query<SkillDto, SkillDtoFilter> query) {
        Stream<SkillDto> stream = skillService.getAllSkill().stream();

        // Filtering
        if (query.getFilter().isPresent()) {
            stream = stream.filter(
                skill -> query.getFilter().get()
                    .test(skill)
            );
        }

        // Sorting
        if (!query.getSortOrders().isEmpty()) {
            stream = stream.sorted(
                sortComparator(query.getSortOrders())
            );
        }

        // Pagination
        return stream
            .skip(query.getOffset())
            .limit(query.getLimit());
    }

    @Override
    protected int sizeInBackEnd(Query<SkillDto, SkillDtoFilter> query) {
        return (int) fetchFromBackEnd(query).count();
    }

    private static Comparator<SkillDto> sortComparator(List<QuerySortOrder> sortOrders) {
        return sortOrders.stream()
            .map(sortOrder -> {
                Comparator<SkillDto> comparator = skillFieldComparator(sortOrder.getSorted());
                if (sortOrder.getDirection() == SortDirection.DESCENDING) {
                    comparator = comparator.reversed();
                }
                return comparator;
            })
            .reduce(Comparator::thenComparing)
            .orElse((p1, p2) -> 0);
    }

    private static Comparator<SkillDto> skillFieldComparator(String sorted) {
        if (sorted.equals(SkillsViewTab.GRID_NAME_COLUMN_NAME)) {
            return Comparator.comparing(SkillDto::getName);
        }
        return (p1, p2) -> 0;
    }
}
