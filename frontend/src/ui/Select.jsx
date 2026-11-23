import styled from "styled-components";

/** Select styled like the text inputs. */
const Select = styled.select`
  border: 1px solid var(--color-grey-300);
  background-color: var(--color-grey-0);
  border-radius: var(--border-radius-sm);
  padding: 0.8rem 1.2rem;
  font-size: 1.4rem;
  box-shadow: var(--shadow-sm);
  min-width: ${({ $compact }) => ($compact ? "12rem" : "18rem")};
  max-width: 100%;
`;

export default Select;
