import styled from "styled-components";
import { media } from "../styles/breakpoints";

const EntranceForm = styled.div`
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3.2rem;
  padding: 3.2rem;
  width: 100%;
  max-width: 52rem;

  opacity: 0;
  animation: fadeIn 1s ease-in-out forwards;

  @keyframes fadeIn {
    from {
      opacity: 0;
    }
    to {
      opacity: 1;
    }
  }

  ${media.mobile} {
    gap: 2.4rem;
    padding: 1.6rem 0;
  }
`;

export default EntranceForm;
