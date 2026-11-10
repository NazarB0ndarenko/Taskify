import styled from "styled-components";

/** Lets wide tables scroll horizontally on small screens instead of breaking the layout. */
const TableScroll = styled.div`
  width: 100%;
  overflow-x: auto;

  table {
    min-width: 60rem;
  }
`;

export default TableScroll;
