import styled from "styled-components";

/** Lets wide tables scroll horizontally on small screens instead of breaking the layout. */
const TableScroll = styled.div`
  width: 100%;
  min-width: 0;
  overflow-x: auto;
  /* room for the table's shadow, which overflow would otherwise clip */
  padding: 0.4rem 0.4rem 1.2rem;
  margin: -0.4rem -0.4rem -1.2rem;

  table {
    min-width: ${({ $minWidth }) => $minWidth || "60rem"};
  }
`;

export default TableScroll;
