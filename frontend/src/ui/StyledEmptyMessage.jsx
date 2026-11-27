import styled from "styled-components";

/** Placeholder card for empty, error and "no access" states. */
export const StyledEmptyMessage = styled.div`
  width: 100%;
  padding: 3.2rem 2.4rem;
  text-align: center;
  border: 1px dashed var(--color-grey-300);
  border-radius: 1.2rem;
  background-color: var(--color-grey-0);
  color: var(--color-grey-600);
  font-size: 1.8rem;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 0.8rem;

  svg {
    vertical-align: middle;
  }

  button {
    margin-top: 1.6rem;
  }
`;
