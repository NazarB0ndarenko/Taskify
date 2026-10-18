import styled from "styled-components";

/** Label above its control; stacks nicely on narrow screens. */
const Field = styled.label`
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  font-size: 1.4rem;
  font-weight: 500;
  color: var(--color-grey-700);
  text-align: left;
  flex: 1;
  min-width: 20rem;

  small {
    font-weight: 400;
    color: var(--color-grey-500);
  }
`;

export default Field;
