import { Navigate, Outlet } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";
import { homePathFor } from "../../helpers/roles";

/**
 * Renders the nested routes only for the given role; everyone else goes to their own home page.
 * The backend enforces the same rules, this only keeps users away from pages they cannot use.
 */
function RequireRole({ role }) {
  const { user } = useAuthContext();
  if (user?.role !== role) return <Navigate to={homePathFor(user)} replace />;
  return <Outlet />;
}

export default RequireRole;
