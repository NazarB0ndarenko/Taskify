import { Outlet } from "react-router-dom";
import styled from "styled-components";
import { media } from "../styles/breakpoints";

const Layout = styled.div`
  height: 100vh;
  display: grid;
  grid-template-columns: 3fr 2fr;

  ${media.tablet} {
    grid-template-columns: 1fr;
  }
`;

const Wallpaper = styled.div`
  position: relative;
  box-shadow: -10px 0px 25px rgba(0, 0, 0, 0.25);
  background-image: url("/bg.jpg");
  background-size: cover;
  background-position: center;
  filter: blur(0.5px);

  ${media.tablet} {
    display: none;
  }

  &::after {
    content: "";
    position: absolute;
    inset: 0;
    background-color: rgba(0, 0, 0, 0.2);
    z-index: 1;
  }
`;

/* scrolls on short screens; the form centres itself with margin: auto, so its top is never cut off */
const Main = styled.main`
  display: flex;
  overflow-y: auto;
  padding: 2.4rem;
  background-color: var(--color-brand-100);

  & > * {
    margin: auto;
  }

  ${media.mobile} {
    padding: 1.6rem;
  }
`;

function EntranceLayout() {
  return (
    <Layout>
      <Main>
        <Outlet />
      </Main>
      <Wallpaper />
    </Layout>
  );
}

export default EntranceLayout;
