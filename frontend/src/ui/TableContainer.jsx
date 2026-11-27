import styled from "styled-components";
import { media } from "../styles/breakpoints";

/** Main content (usually a table) with a narrow side column; the side column moves below on smaller screens. */
export const TableContainer = styled.div`
  display: grid;
  grid-template-columns: minmax(0, 3fr) minmax(22rem, 1fr);
  column-gap: 3.2rem;
  row-gap: 3.2rem;
  align-items: start;

  ${media.laptop} {
    grid-template-columns: minmax(0, 1fr);
  }
`;
