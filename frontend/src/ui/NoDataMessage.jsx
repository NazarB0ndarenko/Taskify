import { TbMoodEmptyFilled } from "react-icons/tb";
import { StyledEmptyMessage } from "./StyledEmptyMessage";

/** Standard "No <subject> for display" placeholder; extra content goes below the message. */
function NoDataMessage({ subject = "data", children }) {
  return (
    <StyledEmptyMessage>
      <p>
        No {subject} for display <TbMoodEmptyFilled />
      </p>
      {children}
    </StyledEmptyMessage>
  );
}

export default NoDataMessage;
