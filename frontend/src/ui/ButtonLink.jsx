import { NavLink } from "react-router-dom";
import styled from "styled-components";
import { buttonStyles } from "./Button";

/**
 * A link that looks like a Button (navigation must be a link, not a <button> inside an <a>).
 * Props: $size, $variation (as on Button) and $showActive to mark the link of the current page.
 */
const ButtonLink = styled(NavLink)`
  ${buttonStyles}

  ${({ $showActive }) =>
    $showActive &&
    `
    &.active {
      box-shadow: 0 0 0 3px var(--color-brand-200);
      font-weight: 600;
    }
  `}
`;

export default ButtonLink;
