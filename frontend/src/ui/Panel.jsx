import styled from "styled-components";
import { media } from "../styles/breakpoints";

/** White content card in the style of the existing option panels. */
const Panel = styled.section`
  border-radius: 1.2rem;
  background-color: var(--color-grey-0);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  padding: 2.4rem 3.2rem;
  display: flex;
  flex-direction: column;
  gap: 2rem;
  min-width: 0;

  ${media.mobile} {
    padding: 2rem 1.6rem;
  }
`;

export default Panel;
