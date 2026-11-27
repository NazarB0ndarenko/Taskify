import React from "react";
import { formatDate } from "../../helpers/functions";
import ButtonLink from "../../ui/ButtonLink";

import { CellActions, StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import CreateProjectButton from "./CreateProjectButton";
import { useAuthContext } from "../../context/AuthContext";
import NoDataMessage from "../../ui/NoDataMessage";
import PersonInfo from "../../ui/PersonInfo";

export const MyProjects = ({ data, pagination }) => {
  const { user } = useAuthContext();

  const projects = data || [];
  if (projects?.length === 0) {
    return (
      <NoDataMessage>
        <p>Try to create a new project</p>
        <CreateProjectButton size="large" />
      </NoDataMessage>
    );
  }

  return (
    <TableScroll>
      <StyledTable $hasFooter={pagination !== null}>
        <thead>
          <tr>
            <th>Title</th>
            <th>Description</th>
            <th>Creation date</th>
            <th>Owner</th>
            <th>Action</th>
          </tr>
        </thead>
        <tbody>
          {data.map((project, rowIndex) => {
            return (
              <tr key={rowIndex}>
                <td>{project.title}</td>
                <td>{project.description}</td>
                <td>{formatDate(project.createdAt)}</td>
                <td
                  className={
                    user.id === project.owner.userId ? "red-highlight" : ""
                  }
                >
                  <PersonInfo person={project.owner} />
                </td>
                <td>
                  <CellActions>
                    <ButtonLink to={`/projects/${project.id}`} $size="small">
                      Open
                    </ButtonLink>
                  </CellActions>
                </td>
              </tr>
            );
          })}
        </tbody>
        <tfoot>
          <tr>
            <td className="footer-pagination" colSpan={5}>
              {pagination}
            </td>
          </tr>
        </tfoot>
      </StyledTable>
    </TableScroll>
  );
};
