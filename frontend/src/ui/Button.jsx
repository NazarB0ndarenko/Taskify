import styled, { css } from "styled-components";

const sizes = {
  small: css`
    font-size: 1.2rem;
    padding: 0.4rem 0.8rem;
    text-transform: uppercase;
    font-weight: 600;
    text-align: center;
  `,
  medium: css`
    font-size: 1.4rem;
    padding: 1.2rem 1.6rem;
    font-weight: 500;
  `,
  large: css`
    font-size: 1.6rem;
    padding: 1.2rem 2.4rem;
    font-weight: 500;
  `,
};

const variations = {
  primary: css`
    color: var(--color-brand-50);
    background-color: var(--color-brand-600);

    &:hover:not(:disabled) {
      background-color: var(--color-brand-700);
    }
  `,
  secondary: css`
    color: var(--color-grey-600);
    background: var(--color-grey-0);
    border: 1px solid var(--color-grey-200);

    &:hover:not(:disabled) {
      background-color: var(--color-grey-100);
      color: var(--color-grey-800);
    }
  `,
  danger: css`
    color: var(--color-red-100);
    background-color: var(--color-red-700);

    &:hover:not(:disabled) {
      background-color: var(--color-red-800);
    }
  `,
};

/*
 * Shared by <Button> and <ButtonLink>. Props: size / variation on Button, or the transient $size / $variation
 * (used by ButtonLink so they are not passed on to the <a> element).
 */
export const buttonStyles = css`
  border: none;
  border-radius: var(--border-radius-sm);
  box-shadow: var(--shadow-sm);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 0.6rem;
  /* overrides the global "button:has(svg)" rule, so icon buttons match the height of text buttons */
  line-height: 1.5;

  ${(props) => sizes[props.$size || props.size || "medium"]}
  ${(props) => variations[props.$variation || props.variation || "primary"]}

  &:disabled {
    opacity: 0.6;
  }
`;

const Button = styled.button`
  ${buttonStyles}
`;

Button.defaultProps = {
  variation: "primary",
  size: "medium",
};

export default Button;
