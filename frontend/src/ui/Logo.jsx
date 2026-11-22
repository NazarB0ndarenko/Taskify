import styled from "styled-components";

const StyledLogo = styled.img`
  width: ${({ size }) => (size === "mini" ? "25rem" : "min(32rem, 70%)")};
  max-width: 100%;
  border-radius: 50%;
  display: block;

  /* keep the sign-in form visible without scrolling on short laptop screens */
  @media (max-height: 760px) {
    ${({ size }) => size !== "mini" && "width: min(20rem, 50%);"}
  }
`;

const Logo = ({ size = "mini" }) => (
  <StyledLogo size={size} src="/1.svg" alt="Logo" />
);

export default Logo;
