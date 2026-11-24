import { useAuthContext } from "../context/AuthContext";
import Heading from "../ui/Heading";
import { TableContainer } from "../ui/TableContainer";
import Panel from "../ui/Panel";
import { OptionParameter } from "../ui/OptionParameter";
import useUserInteractions from "../features/interactions/useUserInteractions";
import { UserInvitations } from "../features/interactions/UserInvitations";
import ButtonLink from "../ui/ButtonLink";

function Invitations() {
  const { logout } = useAuthContext();
  const { interactions: invtations } = useUserInteractions(
    "invitations",
    logout,
  );
  return (
    <>
      <Heading spacing={2} as="h1">
        My Invitations
      </Heading>
      <TableContainer>
        <Panel>
          <UserInvitations invitations={invtations} />
        </Panel>
        <OptionParameter style={{ display: "flex", justifyContent: "center" }}>
          <ButtonLink to="/interactions/applications" $size="large">
            Check applications
          </ButtonLink>
        </OptionParameter>
      </TableContainer>
    </>
  );
}

export default Invitations;
