import styled from "styled-components";

const headingStyles = (fontSize, fontWeight) => {
  return `
    font-size: ${fontSize}rem;
    font-weight: ${fontWeight};
  `;
};

/*
 * h1: page title · h2: section / dialog title · h3: sub-section · h4: large centred title ·
 * h5: small label heading (task fields, board columns). Without "as" it renders an h1.
 */
const Heading = styled.h1`
  line-height: 1.25;
  ${(props) => (!props.as || props.as === "h1") && headingStyles(3.2, 600)}
  ${(props) => props.as === "h2" && headingStyles(2.4, 600)}
  ${(props) => props.as === "h3" && headingStyles(2, 500)}
  ${(props) =>
    props.as === "h4" && headingStyles(3, 600) + "text-align: center"}
  ${(props) => props.as === "h5" && headingStyles(1.6, 600) + "text-align: left"}

  ${(props) => props.spacing && `letter-spacing: ${props.spacing}px`}
`;

export default Heading;
