import { Navigate } from "react-router-dom";
import { useAuthContext } from "../context/AuthContext";
import { homePathFor } from "../helpers/roles";

/** "/dashboard" has no page of its own: every role is sent to its home page. */
function Dashboard() {
  const { user } = useAuthContext();
  return <Navigate to={homePathFor(user)} replace />;
}

export default Dashboard;
