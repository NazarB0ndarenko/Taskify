import styled from "styled-components";
import { media } from "../styles/breakpoints";

/** Label and control on one row; they stack on phones. */
export const FormLine = styled.div`
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 2.4rem;
  align-items: center;

  &:last-of-type {
    margin-bottom: 2rem;
  }

  label {
    text-align: left;
    flex: 0 0 30%;
  }

  ${media.mobile} {
    flex-direction: column;
    align-items: stretch;
    gap: 0.6rem;

    label {
      flex-basis: auto;
    }
  }
`;
