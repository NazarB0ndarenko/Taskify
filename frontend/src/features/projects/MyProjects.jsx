import React from "react";
import { formatDate } from "../../helpers/functions";
import Button from "../../ui/Button";

import { StyledTable } from "../../ui/StyledTable";
import CreateProjectButton from "./CreateProjectButton";
import { Link } from "react-router-dom";
import styled from "styled-components";
import { useAuthContext } from "../../context/AuthContext";
import NoDataMessage from "../../ui/NoDataMessage";
import PersonInfo from "../../ui/PersonInfo";

const Th = styled.th`
  display: flex;
  flex-direction: column;
  gap: 1rem;
  align-items: center;
`;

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

  const columns = Object.keys(data[0]);

  return (
    <StyledTable hasFooter={pagination !== null}>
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
              <th>{project.title}</th>
              <th>{project.description}</th>
              <th>{formatDate(project.createdAt)}</th>
              <th
                className={
                  user.id === project.owner.userId ? "red-highlight" : ""
                }
              >
                <PersonInfo person={project.owner} />
              </th>
              <Th>
                <Link to={`/projects/${project.id}`}>
                  <Button size="small">Open</Button>
                </Link>
              </Th>
            </tr>
          );
        })}
      </tbody>
      <tfoot>
        <tr>
          <td className="footer-pagination" colSpan={columns.length}>
            {pagination}
          </td>
        </tr>
      </tfoot>
    </StyledTable>
  );
};
