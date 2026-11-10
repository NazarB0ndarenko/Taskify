import styled, { css } from "styled-components";

const tones = {
  blue: css`
    color: var(--color-blue-700);
    background-color: var(--color-blue-100);
  `,
  yellow: css`
    color: var(--color-yellow-700);
    background-color: var(--color-yellow-100);
  `,
  green: css`
    color: var(--color-green-700);
    background-color: var(--color-green-100);
  `,
  silver: css`
    color: var(--color-silver-700);
    background-color: var(--color-silver-100);
  `,
  red: css`
    color: var(--color-red-700);
    background-color: var(--color-red-100);
  `,
  indigo: css`
    color: var(--color-indigo-700);
    background-color: var(--color-indigo-100);
  `,
};

/** Small rounded label for statuses and categories. */
const Badge = styled.span`
  display: inline-block;
  padding: 0.4rem 1.2rem;
  border-radius: 100px;
  font-size: 1.2rem;
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.04rem;
  white-space: nowrap;

  ${({ tone }) => tones[tone] || tones.silver}
`;

export default Badge;
