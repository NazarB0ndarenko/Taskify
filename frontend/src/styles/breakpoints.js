/**
 * Shared media queries, so every component switches layout at the same widths.
 *   laptop: board and side panels get tighter (standard laptops and smaller)
 *   tablet: the sidebar becomes a top navigation bar and side columns stack
 *   mobile: phones; form rows stack and paddings shrink
 */
export const media = {
  laptop: "@media (max-width: 1200px)",
  tablet: "@media (max-width: 900px)",
  mobile: "@media (max-width: 600px)",
};
