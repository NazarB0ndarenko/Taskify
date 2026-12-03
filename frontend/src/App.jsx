import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { ReactQueryDevtools } from "@tanstack/react-query-devtools";
import { Toaster } from "react-hot-toast";
import GlobalStyles from "./styles/GlobalStyles";
import AppLayout from "./ui/AppLayout";
import ProtectedRoute from "./features/authentication/ProtectedRoute";

import Login from "./pages/Login";
import PageNotFound from "./pages/PageNotFound";
import EntranceLayout from "./ui/EntranceLayout";
import Register from "./pages/Register";
import ForgotPassword from "./pages/ForgotPassword";
import OAuthCallback from "./pages/OAuthCallback";
import VerifyEmail from "./pages/VerifyEmail";
import Reports from "./pages/Reports";
import Moderation from "./pages/Moderation";
import Admin from "./pages/Admin";
import RequireRole from "./features/authentication/RequireRole";
import { ROLES } from "./helpers/roles";
import { AuthProvider } from "./context/AuthContext";
import AllProjects from "./pages/AllProjects";
import Dashboard from "./pages/Dashboard";
import MyProjectsPage from "./pages/MyProjectsPage";
import Invitations from "./pages/Invitations";
import Applications from "./pages/Applications";
import Project from "./pages/Project";
import Tasks from "./features/tasks/Tasks";
import Members from "./features/projects/Members";
import ProjectStatistics from "./features/projects/ProjectStatistics";
import OwnerPanel from "./features/projects/OwnerPanel";
import ProjectInvitations from "./features/projects/ProjectInvitations";
import ProjectApplications from "./features/projects/ProjectApplications";

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 0,
    },
  },
});

function App() {
  return (
    <>
      <QueryClientProvider client={queryClient}>
        <GlobalStyles />
        <AuthProvider>
          <ReactQueryDevtools />
          <BrowserRouter>
            <Routes>
              <Route
                element={
                  <ProtectedRoute>
                    <AppLayout />
                  </ProtectedRoute>
                }
              >
                <Route index element={<Navigate replace to="dashboard" />} />
                <Route path="dashboard" element={<Dashboard />} />
                <Route element={<RequireRole role={ROLES.USER} />}>
                  <Route path="projects-all" element={<AllProjects />} />
                  <Route path="projects-mine" element={<MyProjectsPage />} />
                  <Route path="projects/:id" element={<Project />}>
                    <Route index element={<Navigate replace to="tasks" />} />
                    <Route path="tasks" element={<Tasks />} />
                    <Route path="members" element={<Members />} />
                    <Route path="statistics" element={<ProjectStatistics />} />
                    <Route path="owner-panel" element={<OwnerPanel />}>
                      <Route
                        index
                        element={<Navigate replace to="invitations" />}
                      />
                      <Route
                        path="invitations"
                        element={<ProjectInvitations />}
                      />
                      <Route
                        path="applications"
                        element={<ProjectApplications />}
                      />
                    </Route>
                  </Route>
                  <Route path="interactions">
                    <Route
                      index
                      element={<Navigate replace to="invitations" />}
                    />
                    <Route path="invitations" element={<Invitations />} />
                    <Route path="applications" element={<Applications />} />
                  </Route>
                  <Route path="reports" element={<Reports />} />
                </Route>
                <Route element={<RequireRole role={ROLES.MODERATOR} />}>
                  <Route path="moderation" element={<Moderation />} />
                </Route>
                <Route element={<RequireRole role={ROLES.ADMIN} />}>
                  <Route path="admin" element={<Admin />} />
                </Route>
              </Route>
              <Route element={<EntranceLayout />}>
                <Route path="login" element={<Login />} />
                <Route path="register" element={<Register />} />
                <Route path="forgot-password" element={<ForgotPassword />} />
                <Route path="verify-email" element={<VerifyEmail />} />
              </Route>
              <Route path="oauth2/callback" element={<OAuthCallback />} />
              <Route path="*" element={<PageNotFound />} />
            </Routes>
          </BrowserRouter>
          <Toaster
            position="top-center"
            gutter={12}
            containerStyle={{ margin: "8px" }}
            toastOptions={{
              success: {
                duration: 3000,
              },
              error: {
                duration: 5000,
              },
              style: {
                fontSize: "16px",
                maxWidth: "400px",
                padding: "16px 24px",
                backgroundColor: "var(--color-grey-0)",
                color: "var(--color-grey-700)",
                textAlign: "center",
              },
            }}
          />
        </AuthProvider>
      </QueryClientProvider>
    </>
  );
}

export default App;
