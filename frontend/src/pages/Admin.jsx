import Heading from "../ui/Heading";
import Panel from "../ui/Panel";
import Moderators from "../features/admin/Moderators";
import DisableAccount from "../features/admin/DisableAccount";

function Admin() {
  return (
    <>
      <Heading as="h1">Administration</Heading>
      <Panel>
        <Heading as="h2">Moderators</Heading>
        <p>Moderators review user reports. Promote an existing account or remove the role.</p>
        <Moderators />
      </Panel>
      <Panel>
        <Heading as="h2">Disable an account</Heading>
        <p>Use this for accounts that must not access Taskify anymore.</p>
        <DisableAccount />
      </Panel>
    </>
  );
}

export default Admin;
