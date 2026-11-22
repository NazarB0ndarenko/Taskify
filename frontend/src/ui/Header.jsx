import styled from "styled-components";
import Button from "./Button";
import { useAuthContext } from "../context/AuthContext";
import NotificationsAlarm from "../features/notifications/NotificationsAlarm";
import { ROLES } from "../helpers/roles";
import { media } from "../styles/breakpoints";

const StyledHeader = styled.header`
  padding: 1.2rem 4.8rem;
  border-bottom: 2.5px solid var(--color-brand-600);
  background-color: var(--color-grey-0);
  z-index: 1000;

  display: flex;
  gap: 2.4rem;
  align-items: center;
  justify-content: flex-end;

  ${media.laptop} {
    padding: 1.2rem 3.2rem;
  }

  ${media.mobile} {
    padding: 1rem 1.6rem;
    gap: 1.6rem;
  }
`;

const Email = styled.p`
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;

  ${media.mobile} {
    font-size: 1.4rem;
  }
`;

function Header() {
  const { logout, user } = useAuthContext();
  return (
    <StyledHeader>
      <Email title={user.email}>{user.email}</Email>
      {/* notifications belong to the regular user area */}
      {user.role === ROLES.USER && <NotificationsAlarm />}
      <Button onClick={logout} size="small">
        Logout
      </Button>
    </StyledHeader>
  );
}

export default Header;
