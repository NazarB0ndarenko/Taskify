import Heading from "../ui/Heading";
import Panel from "../ui/Panel";
import ReportForm from "../features/reports/ReportForm";
import MyReports from "../features/reports/MyReports";

function Reports() {
  return (
    <>
      <Heading as="h1">Reports</Heading>
      <Panel>
        <Heading as="h2">Report a user</Heading>
        <p>
          Tell the moderators about spam, offensive behaviour or rule violations. Your report is
          only visible to moderators.
        </p>
        <ReportForm />
      </Panel>
      <Panel>
        <Heading as="h2">My reports</Heading>
        <MyReports />
      </Panel>
    </>
  );
}

export default Reports;
