import { useAuthContext } from "../context/AuthContext";
import Heading from "../ui/Heading";
import { TableContainer } from "../ui/TableContainer";
import Panel from "../ui/Panel";
import { OptionParameter } from "../ui/OptionParameter";
import useUserInteractions from "../features/interactions/useUserInteractions";
import ButtonLink from "../ui/ButtonLink";
import { UserApplications } from "../features/interactions/UserApplications";

function Applications() {
  const { logout } = useAuthContext();
  const { interactions: applications } = useUserInteractions(
    "applications",
    logout,
  );

  return (
    <>
      <Heading spacing={2} as="h1">
        My Applications
      </Heading>
      <TableContainer>
        <Panel>
          <UserApplications applications={applications} />
        </Panel>
        <OptionParameter style={{ display: "flex", justifyContent: "center" }}>
          <ButtonLink to="/interactions/invitations" $size="large">
            Check invitations
          </ButtonLink>
        </OptionParameter>
      </TableContainer>
    </>
  );
}

export default Applications;
