import React from "react";

import { formatDate } from "../../helpers/functions";
import Button from "../../ui/Button";
import ButtonLink from "../../ui/ButtonLink";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "./ConfirmForm";
import { useQueryClient } from "@tanstack/react-query";
import { CellActions, StyledTable } from "../../ui/StyledTable";
import TableScroll from "../../ui/TableScroll";
import { applyToJoin } from "../services/apiProjects";
import CreateProjectButton from "./CreateProjectButton";
import NoDataMessage from "../../ui/NoDataMessage";
import PersonInfo from "../../ui/PersonInfo";
import Badge from "../../ui/Badge";

export const PublicProjects = ({ data, pagination }) => {
  const queryClient = useQueryClient();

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
                <td>
                  <PersonInfo person={project.owner} />
                </td>
                <td>
                  <CellActions>
                    <ButtonLink to={`/projects/${project.id}`} $size="small">
                      Open
                    </ButtonLink>
                    {!(project.member || project.hasPendingRequest) && (
                      <Modal
                        triggerElement={
                          <Button size="small" variation="secondary">
                            Apply
                          </Button>
                        }
                      >
                        <ConfirmForm
                          action={(e) => {
                            applyToJoin(project.id, queryClient);
                          }}
                        >
                          Are you sure you want to send the application to join
                          this project?
                        </ConfirmForm>
                      </Modal>
                    )}
                    {project.hasPendingRequest && (
                      <Badge tone="yellow">Pending</Badge>
                    )}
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
