import usePagination from "../hooks/usePagination";
import { HiChevronRight, HiChevronLeft } from "react-icons/hi2";
import styled from "styled-components";
import { FaRegCircle, FaCircle } from "react-icons/fa6";
import { media } from "../styles/breakpoints";

// with more pages than this the dots would overflow, so only the "x of y" text is shown
const MAX_DOTS = 10;

const StyledPagination = styled.div`
  width: 100%;
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  font-size: 1.2rem;
  padding: 1rem;
  gap: 1.6rem;
  border: 1px solid var(--color-brand-900);
  border-radius: 6px;
`;

const Buttons = styled.div`
  display: flex;
  gap: 1rem;
`;

const PaginationButton = styled.button`
  display: flex;
  align-items: center;
  gap: 5px;
  font-size: inherit;
  padding: 0.5rem 1rem;
  background-color: var(--color-brand-600);
  color: var(--color-grey-0);
  border-radius: 6px;
  border: 1px solid var(--color-brand-600);

  &:hover:not(:disabled) {
    background-color: var(--color-brand-700);
  }

  &:disabled {
    color: var(--color-grey-400);
    background-color: var(--color-grey-0);
    border-color: var(--color-grey-300);
  }
`;

const PageTracker = styled.div`
  display: flex;
  flex-direction: row;
  gap: 1rem;
  align-items: center;
  color: var(--color-brand-600);

  ${media.mobile} {
    display: none;
  }
`;

/** Page indicator with back/forward buttons; the parent decides where the page number lives. */
export function PaginationControls({ currentPage, pagesTotal, onPrev, onNext }) {
  if (!pagesTotal || pagesTotal < 2) return null;

  return (
    <StyledPagination>
      <p>
        Currently on {currentPage}. of {pagesTotal}
      </p>
      {pagesTotal <= MAX_DOTS && (
        <PageTracker aria-hidden="true">
          {Array.from({ length: pagesTotal }, (_, index) => index + 1).map(
            (pageNum) =>
              pageNum === currentPage ? (
                <FaCircle key={pageNum} />
              ) : (
                <FaRegCircle key={pageNum} />
              ),
          )}
        </PageTracker>
      )}
      <Buttons>
        <PaginationButton
          type="button"
          onClick={onPrev}
          disabled={currentPage === 1}
        >
          <HiChevronLeft />
          <span>Back</span>
        </PaginationButton>
        <PaginationButton
          type="button"
          disabled={currentPage === pagesTotal}
          onClick={onNext}
        >
          <span>Forward</span>
          <HiChevronRight />
        </PaginationButton>
      </Buttons>
    </StyledPagination>
  );
}

/** Pagination kept in the "page" URL search parameter. */
function Pagination({ pagesTotal }) {
  const { currentPage, prev, next } = usePagination(pagesTotal);

  return (
    <PaginationControls
      currentPage={currentPage}
      pagesTotal={pagesTotal}
      onPrev={prev}
      onNext={next}
    />
  );
}

export default Pagination;
