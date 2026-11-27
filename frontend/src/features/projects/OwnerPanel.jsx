import styled from "styled-components";
import Heading from "../../ui/Heading";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "./ConfirmForm";
import Button from "../../ui/Button";
import { useQueryClient } from "@tanstack/react-query";
import { deleteProject, updateProject } from "../services/apiProjects";
import { StyledEmptyMessage } from "../../ui/StyledEmptyMessage";
import { useContext, useEffect, useState } from "react";
import { ProjectContext } from "../../pages/Project";
import { MyLink } from "../../ui/MyLink";
import { FormLine } from "../../ui/FormLine";
import Input from "../../ui/Input";
import useOwnerInfo from "./useOwnerInfo";
import { useAuthContext } from "../../context/AuthContext";
import { StyledCheckbox } from "../../ui/StyledCheckbox";
import { Textarea } from "../../ui/Textarea";
import { Outlet } from "react-router-dom";
import Panel from "../../ui/Panel";

const Main = styled.div`
  display: flex;
  flex-direction: column;
  gap: 3.2rem;
`;

const Buttons = styled.div`
  display: flex;
  flex-direction: row;
  flex-wrap: wrap;
  gap: 1rem;
`;

function OwnerPanel() {
  const queryClient = useQueryClient();
  const { logout } = useAuthContext();
  const { canManageProject, project } = useContext(ProjectContext);

  const { maxParticipants: oldMaxParticipants, isPublic: oldIsPublic } =
    useOwnerInfo({ projectId: project.id, logout });
  const [title, setTitle] = useState(project.title);
  const [description, setDescription] = useState(project.description);
  const [maxParticipants, setMaxParticipants] = useState();
  const [isPublic, setIsPublic] = useState();

  useEffect(() => {
    setMaxParticipants(oldMaxParticipants);
    setIsPublic(oldIsPublic);
  }, [oldMaxParticipants, oldIsPublic]);

  if (!canManageProject)
    return (
      <StyledEmptyMessage>
        Only the project owner can see this page :(
        <MyLink to="/">Go home</MyLink>
      </StyledEmptyMessage>
    );

  return (
    <Main>
      <Panel>
        <Heading as="h2">Manage project</Heading>
        <Buttons>
          <Modal
            triggerElement={<Button variation="danger">Delete project</Button>}
          >
            <ConfirmForm
              action={async () => deleteProject(project.id, queryClient)}
            >
              Are you sure you want to delete this project? This action cannot
              be reversed.
            </ConfirmForm>
          </Modal>
          <Modal
            triggerElement={<Button>Update project info and settings</Button>}
          >
            <ConfirmForm
              heading="Update project settings"
              width={70}
              action={async () =>
                updateProject(
                  project.id,
                  { title, description, maxParticipants, isPublic },
                  queryClient,
                )
              }
            >
              <FormLine>
                <label htmlFor="project-settings-title">Title</label>
                <Input
                  id="project-settings-title"
                  name="title"
                  value={title}
                  onChange={(e) => setTitle(e.target.value)}
                  type="text"
                  placeholder="Example project name"
                />
              </FormLine>
              <FormLine>
                <label htmlFor="project-settings-maxParticipants">
                  Members number (max)
                </label>
                <Input
                  id="project-settings-maxParticipants"
                  name="maxParticipants"
                  value={maxParticipants}
                  onChange={(e) => setMaxParticipants(+e.target.value)}
                  type="number"
                  min={1}
                  max={20}
                />
              </FormLine>
              <FormLine>
                <label htmlFor="project-settings-isPublic">Is public</label>
                <StyledCheckbox>
                  <input
                    id="project-settings-isPublic"
                    name="isPublic"
                    checked={isPublic}
                    onChange={(e) => setIsPublic(e.target.checked)}
                    type="checkbox"
                  />
                </StyledCheckbox>
              </FormLine>
              <FormLine>
                <label htmlFor="project-settings-description">
                  Description
                </label>
                <Textarea
                  id="project-settings-description"
                  name="description"
                  value={description}
                  onChange={(e) => setDescription(e.target.value)}
                  placeholder="Short description of the project"
                />
              </FormLine>
            </ConfirmForm>
          </Modal>
        </Buttons>
      </Panel>
      <Outlet />
    </Main>
  );
}

export default OwnerPanel;
