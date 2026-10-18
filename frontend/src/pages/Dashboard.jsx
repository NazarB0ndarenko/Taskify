import { useAuthContext } from "../context/AuthContext";
import { homePathFor } from "../helpers/roles";
import { Navigate } from "react-router-dom";
import Heading from "../ui/Heading";

function Dashboard() {
  const { user } = useAuthContext();
  if (true) return <Navigate to={homePathFor(user)} replace />;
  return (
    <>
      <Heading spacing={2} as="h1">
        Dashboard
      </Heading>
      {/* <InProgress /> */}
    </>
  );
}

export default Dashboard;
