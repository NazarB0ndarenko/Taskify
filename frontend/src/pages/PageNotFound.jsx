import styled from "styled-components";
import Heading from "../ui/Heading";
import { MyLink } from "../ui/MyLink";

const FullPage = styled.main`
  min-height: 100vh;
  background-color: var(--color-brand-100);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 2.4rem;
`;

const Box = styled.div`
  background-color: var(--color-grey-0);
  border-radius: 1.2rem;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
  padding: 4.8rem 3.2rem;
  max-width: 52rem;
  width: 100%;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1.2rem;
`;

const Code = styled.p`
  font-size: 6.4rem;
  font-weight: 700;
  line-height: 1;
  color: var(--color-brand-600);
`;

function PageNotFound() {
  return (
    <FullPage>
      <Box>
        <Code>404</Code>
        <Heading as="h1">Page not found</Heading>
        <p>The page you are looking for does not exist or has been moved.</p>
        <MyLink to="/">Go home</MyLink>
      </Box>
    </FullPage>
  );
}

export default PageNotFound;
