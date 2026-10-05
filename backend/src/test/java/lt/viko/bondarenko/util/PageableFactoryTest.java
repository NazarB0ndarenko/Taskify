package lt.viko.bondarenko.util;

import lt.viko.bondarenko.exception.InvalidInputException;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PageableFactoryTest {

    private static final Sort SORT = Sort.by("createdAt");

    @Test
    void convertsOneBasedPageToZeroBased() {
        Pageable pageable = PageableFactory.of(3, 5, SORT);

        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort()).isEqualTo(SORT);
    }

    @Test
    void nullPageReturnsEverythingOnFirstPage() {
        Pageable pageable = PageableFactory.of(null, 5, SORT);

        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void rejectsNonPositivePageAndSize() {
        assertThatThrownBy(() -> PageableFactory.of(0, 5, SORT)).isInstanceOf(InvalidInputException.class);
        assertThatThrownBy(() -> PageableFactory.of(1, 0, SORT)).isInstanceOf(InvalidInputException.class);
    }

    @Test
    void sortIsDescendingOnlyForDesc() {
        assertThat(PageableFactory.sort("title", "DESC").getOrderFor("title").isDescending()).isTrue();
        assertThat(PageableFactory.sort("title", "asc").getOrderFor("title").isAscending()).isTrue();
        assertThat(PageableFactory.sort("title", "anything").getOrderFor("title").isAscending()).isTrue();
    }
}
