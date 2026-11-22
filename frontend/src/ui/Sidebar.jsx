import styled from "styled-components";
import { NavLink } from "react-router-dom";
import Logo from "./Logo";
import { IoDocumentsSharp, IoDocumentLock } from "react-icons/io5";
import { FaArrowsTurnToDots } from "react-icons/fa6";
import { MdOutlineReportProblem, MdOutlineShield, MdOutlineAdminPanelSettings } from "react-icons/md";
import { useAuthContext } from "../context/AuthContext";
import { ROLES } from "../helpers/roles";
import { media } from "../styles/breakpoints";

const StyledSidebar = styled.aside`
  padding: 3.2rem 2.4rem;
  border-right: 1px solid var(--color-grey-100);
  background-color: var(--color-grey-0);
  grid-row: 1 / span 2;
  display: flex;
  flex-direction: column;
  gap: 3.2rem;
  box-shadow: 10px 0px 5px rgba(0, 0, 0, 0.1);
  z-index: 1000;
  align-items: center;
  overflow-y: auto;

  /* horizontal navigation bar below the header */
  ${media.tablet} {
    grid-row: auto;
    flex-direction: row;
    padding: 0.8rem 1.6rem;
    gap: 1.6rem;
    border-right: none;
    border-bottom: 1px solid var(--color-grey-200);
    box-shadow: 0 4px 6px rgba(0, 0, 0, 0.06);
    overflow-y: visible;
    overflow-x: auto;

    & > img,
    & > div {
      display: none; /* logo and footer */
    }
  }
`;

const StyledNav = styled.ul`
  display: flex;
  flex-direction: column;
  gap: 1rem;
  width: 100%;

  ${media.tablet} {
    flex-direction: row;
    gap: 0.6rem;
  }
`;

const NavItem = styled(NavLink)`
  padding: 1rem 1.2rem;
  display: flex;
  gap: 1rem;
  align-items: center;
  font-size: 1.8rem;
  white-space: nowrap;

  border-radius: 12px;

  &:hover {
    color: var(--color-brand-900);
    background-color: #6365f15a;
  }

  svg {
    font-size: 2.4rem;
    flex-shrink: 0;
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

  ${media.tablet} {
    font-size: 1.5rem;
    padding: 0.8rem 1.2rem;

    svg {
      font-size: 2rem;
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
      <StyledNav>
        {items.map((item) => (
          <NavItem key={item.to} to={item.to}>
            {item.icon}
            {item.label}
          </NavItem>
        ))}
      </StyledNav>
    </StyledSidebar>
  );
}

export default Sidebar;
