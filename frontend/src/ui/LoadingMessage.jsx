import styled, { keyframes } from "styled-components";

const rotate = keyframes`
  to {
    transform: rotate(1turn);
  }
`;

const Wrapper = styled.div`
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 1.2rem;
  padding: 3rem;
  font-size: 1.6rem;
  color: var(--color-grey-500);
`;

const Dot = styled.span`
  width: 2rem;
  height: 2rem;
  border-radius: 50%;
  border: 3px solid var(--color-brand-200);
  border-top-color: var(--color-brand-600);
  animation: ${rotate} 1s infinite linear;
`;

/** Inline loading state for a section (the full-page Spinner covers the whole content area). */
function LoadingMessage({ children = "Loading…" }) {
  return (
    <Wrapper role="status">
      <Dot aria-hidden="true" />
      {children}
    </Wrapper>
  );
}

export default LoadingMessage;
