import { Outlet } from "react-router-dom";
import styled from "styled-components";

import Header from "./Header.jsx";
import Sidebar from "./Sidebar";
import { media } from "../styles/breakpoints";

const StyledAppLayout = styled.div`
  display: grid;
  grid-template-columns: 26rem minmax(0, 1fr);
  grid-template-rows: auto 1fr;
  height: 100vh;

  /* the sidebar turns into a navigation bar under the header */
  ${media.tablet} {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: auto auto 1fr;
  }
`;

const Main = styled.main`
  background-color: var(--color-brand-100);
  padding: 4rem 4.8rem 6.4rem;
  overflow-y: auto;
  min-width: 0;

  ${media.laptop} {
    padding: 3.2rem 3.2rem 4.8rem;
  }

  ${media.mobile} {
    padding: 2.4rem 1.6rem 4rem;
  }
`;

const Container = styled.div`
  max-width: 120rem;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 3.2rem;
  position: relative;

  ${media.mobile} {
    gap: 2.4rem;
  }
`;

function AppLayout() {
  return (
    <StyledAppLayout>
      <Header />
      <Sidebar />
      <Main>
        <Container>
          <Outlet />
        </Container>
      </Main>
    </StyledAppLayout>
  );
}

export default AppLayout;
