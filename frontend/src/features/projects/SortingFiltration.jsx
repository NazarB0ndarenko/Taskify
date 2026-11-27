import styled from "styled-components";

import { IoAddCircleOutline } from "react-icons/io5";
import { MdRemoveCircleOutline } from "react-icons/md";

import { useSearchParams } from "react-router-dom";
import { OptionParameter } from "../../ui/OptionParameter";
import Select from "../../ui/Select";

/* one column beside a table; a row of panels when it moves below the table */
const StyledContainer = styled.div`
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(22rem, 1fr));
  gap: 1.6rem;
`;

const Title = styled.p`
  font-weight: 500;
`;

const NumIncreaser = styled.div`
  display: flex;
  align-items: center;
  gap: 1rem;
`;

const IconButton = styled.button`
  display: flex;
  align-items: center;
  border: none;
  background: none;
  border-radius: 50%;
  font-size: 2.5rem;
  color: var(--color-brand-900);

  &:disabled {
    color: var(--color-brand-200);
  }
`;

const PageSize = styled.span`
  min-width: 2ch;
  text-align: center;
  font-weight: 600;
`;

// the project pages fall back to the same size when the URL has none
const DEFAULT_PAGE_SIZE = 5;
const MAX_PAGE_SIZE = 5;

function SortingFiltration() {
  const [searchParams, setSearchParams] = useSearchParams();
  const size = Number(searchParams.get("size") ?? DEFAULT_PAGE_SIZE);

  function setSize(newSize) {
    searchParams.set("size", newSize);
    setSearchParams(searchParams);
  }

  return (
    <StyledContainer>
      <OptionParameter>
        <Title>Sort by</Title>
        <Select
          $compact
          name="sortBy"
          aria-label="Sort by"
          value={searchParams.get("sortBy") ?? "createdAt"}
          onChange={(e) => {
            searchParams.set("sortBy", e.target.value);
            setSearchParams(searchParams);
          }}
        >
          <option value="createdAt">Creation date</option>
          <option value="title">Title</option>
        </Select>
      </OptionParameter>
      <OptionParameter>
        <Title>Sort direction</Title>
        <Select
          $compact
          name="sortDirection"
          aria-label="Sort direction"
          value={searchParams.get("sortDirection") ?? "desc"}
          onChange={(e) => {
            searchParams.set("sortDirection", e.target.value);
            setSearchParams(searchParams);
          }}
        >
          <option value="desc">Descending</option>
          <option value="asc">Ascending</option>
        </Select>
      </OptionParameter>
      <OptionParameter>
        <Title>Page size</Title>
        <NumIncreaser>
          <IconButton
            type="button"
            aria-label="Decrease page size"
            disabled={size <= 1}
            onClick={() => setSize(size - 1)}
          >
            <MdRemoveCircleOutline />
          </IconButton>
          <PageSize aria-live="polite">{size}</PageSize>
          <IconButton
            type="button"
            aria-label="Increase page size"
            disabled={size >= MAX_PAGE_SIZE}
            onClick={() => setSize(size + 1)}
          >
            <IoAddCircleOutline />
          </IconButton>
        </NumIncreaser>
      </OptionParameter>
    </StyledContainer>
  );
}

export default SortingFiltration;
