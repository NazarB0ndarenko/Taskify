package lt.viko.bondarenko.util;

import lt.viko.bondarenko.exception.InvalidInputException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Builds {@link Pageable}s from the 1-based paging parameters used by the REST API.
 * A {@code null} page means "return everything on a single page".
 */
public final class PageableFactory {

    private PageableFactory() {
    }

    public static Pageable of(Integer page, Integer size, Sort sort) {
        if (page != null && page < 1)
            throw new InvalidInputException("page", page);
        if (size < 1)
            throw new InvalidInputException("size", size);

        return page == null ? PageRequest.of(0, Integer.MAX_VALUE, sort) : PageRequest.of(page - 1, size, sort);
    }

    /** Sorts descending when {@code direction} is "desc" (any case), ascending otherwise. */
    public static Sort sort(String field, String direction) {
        return "desc".equalsIgnoreCase(direction) ? Sort.by(field).descending() : Sort.by(field).ascending();
    }
}
