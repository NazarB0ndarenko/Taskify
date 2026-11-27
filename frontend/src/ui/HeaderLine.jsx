import styled from "styled-components";

/** Section title on the left, controls (filters, sorting) on the right; wraps on narrow screens. */
export const HeaderLine = styled.header`
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 1.6rem;
`;
