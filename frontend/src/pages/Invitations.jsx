import { useAuthContext } from "../context/AuthContext";
import Heading from "../ui/Heading";
import { Link } from "react-router-dom";
import { TableContainer } from "../ui/TableContainer";
import { OptionParameter } from "../ui/OptionParameter";
import useUserInteractions from "../features/interactions/useUserInteractions";
import { UserInvitations } from "../features/interactions/UserInvitations";
import Button from "../ui/Button";

function Invitations() {
  const { logout } = useAuthContext();
  const {
    interactions: invtations,
  } = useUserInteractions("invitations", logout);
  return (
    <>
      <Heading spacing={2} as="h1">
        My Invitations
      </Heading>
      <TableContainer>
        <UserInvitations invitations={invtations} />
        <OptionParameter style={{ display: "flex", justifyContent: "center" }}>
          <Link to="/interactions/applications">
            <Button variation="primary" size="large">
              Check applications
            </Button>
          </Link>
        </OptionParameter>
      </TableContainer>
    </>
  );
}

export default Invitations;
