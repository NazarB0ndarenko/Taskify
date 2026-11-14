import styled from "styled-components";
import { NavLink } from "react-router-dom";
import Logo from "./Logo";
import { IoDocumentsSharp, IoDocumentLock } from "react-icons/io5";
import Footer from "./Footer";
import { FaArrowsTurnToDots } from "react-icons/fa6";
import { MdOutlineReportProblem, MdOutlineShield, MdOutlineAdminPanelSettings } from "react-icons/md";
import { useAuthContext } from "../context/AuthContext";
import { ROLES } from "../helpers/roles";

const StyledSidebar = styled.aside`
  padding: 3.2rem 2.4rem;
  border-right: 1px solid var(--color-grey-100);
  grid-row: 1 / span 2;
  display: flex;
  flex-direction: column;
  gap: 3.2rem;
  /* border-right: 3px solid var(--color-brand-600); */
  box-shadow: 10px 0px 5px rgba(0, 0, 0, 0.1);
  z-index: 1000;
  align-items: center;
`;

const StyledNav = styled.ul`
  display: flex;
  flex-direction: column;
  gap: 1rem;
  width: 90%;
`;

const NavItem = styled(NavLink)`
  padding: 1rem;
  display: flex;
  gap: 1rem;
  align-items: center;
  font-size: 2rem;

  border-radius: 12px;

  &:hover {
    color: var(--color-brand-900);
    background-color: #6365f15a;
  }

  svg {
    font-size: 2.5rem;
    transition: all 300ms;
  }

  &.active {
    font-weight: bold;
    background-color: #b4b4da5a;

    &:hover {
      color: var(--color-brand-900);
      background-color: #6365f15a;
    }
  }
`;

// each role only sees the pages it can use (the backend enforces the same split)
const NAVIGATION = {
  [ROLES.USER]: [
    { to: "/projects-all", icon: <IoDocumentsSharp />, label: "All Projects" },
    { to: "/projects-mine", icon: <IoDocumentLock />, label: "My Projects" },
    { to: "/interactions", icon: <FaArrowsTurnToDots />, label: "Interactions" },
    { to: "/reports", icon: <MdOutlineReportProblem />, label: "Reports" },
  ],
  [ROLES.MODERATOR]: [{ to: "/moderation", icon: <MdOutlineShield />, label: "Moderation" }],
  [ROLES.ADMIN]: [
    { to: "/admin", icon: <MdOutlineAdminPanelSettings />, label: "Administration" },
  ],
};

function Sidebar() {
  const { user } = useAuthContext();
  const items = NAVIGATION[user?.role] || [];

  return (
    <StyledSidebar>
      <Logo size="mini" />
      {/* <Heading as="h2">
        <MainText>Task App Pro</MainText>
      </Heading> */}
      <StyledNav>
        {/* <NavItem to="/dashboard">
          <MdSpaceDashboard />
          Dashboard
        </NavItem> */}
        {items.map((item) => (
          <NavItem key={item.to} to={item.to}>
            {item.icon}
            {item.label}
          </NavItem>
        ))}
      </StyledNav>
      <Footer />
    </StyledSidebar>
  );
}

export default Sidebar;
