import styled from "styled-components";
import Heading from "../../ui/Heading";
import Button from "../../ui/Button";
import { FaPlus } from "react-icons/fa6";
import { Modal } from "../../ui/Modal";
import ConfirmForm from "../projects/ConfirmForm";
import { FormLine } from "../../ui/FormLine";
import Input from "../../ui/Input";
import Select from "../../ui/Select";
import { Textarea } from "../../ui/Textarea";
import { useState } from "react";
import { createTask } from "../services/apiTasks";
import { useQueryClient } from "@tanstack/react-query";
import AssigneeChips from "./AssigneeChips";
import { useProjectContext } from "../../pages/Project";

const Section = styled.div`
  background-color: var(--color-brand-900);
  color: var(--color-grey-0);
  padding: 1.6rem;
  border-radius: 1.2rem;
  min-width: 0;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.3);

  display: flex;
  flex-direction: column;
  gap: 1.2rem;

  h5 {
    text-align: center;
    text-transform: uppercase;
    letter-spacing: 0.1rem;
  }
`;

const Cards = styled.div`
  display: flex;
  flex-direction: column;
  gap: 1rem;

  &:empty {
    display: none;
  }
`;

const Card = styled.button`
  text-align: left;
  border: none;
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  overflow-wrap: anywhere;

  background-color: var(--color-brand-200);
  padding: 1rem 1.2rem;
  font-size: 1.3rem;
  line-height: 1.4;
  border-radius: var(--border-radius-sm);
  color: var(--color-grey-700);
  cursor: pointer;
  transition: transform 200ms, box-shadow 200ms;

  /* lift instead of scaling, so a card never covers its neighbours */
  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 6px 12px rgba(0, 0, 0, 0.25);
  }
`;

function TasksList({ heading, cards, projectId, status, onOpenTask }) {
  const { canManageTasks } = useProjectContext();
  const queryClient = useQueryClient();
  const [title, setTitle] = useState();
  const [description, setDescription] = useState();
  const [priority, setPriority] = useState();
  const [deadline, setDeadline] = useState();

  function clearInput() {
    setTitle("");
    setDescription("");
    setPriority(null);
    setDeadline(null);
  }

  return (
    <Section>
      <Heading as="h5">{heading}</Heading>
      <Cards>
        {cards?.map((card) => (
          <Card key={card.id} type="button" onClick={() => onOpenTask?.(card)}>
            <span>{card.title}</span>
            <AssigneeChips assignees={card.assignees} />
          </Card>
        ))}
      </Cards>
      {/* only owners and managers may create tasks (backend rule) */}
      {canManageTasks && (
        <Modal
          triggerElement={
            <Button>
              <FaPlus />
              Add a card
            </Button>
          }
        >
          <ConfirmForm
            heading="Add a task"
            width={50}
            action={async () => {
              await createTask(
                {
                  title,
                  description,
                  status,
                  priority,
                  deadline,
                  projectId,
                },
                queryClient,
              );
              clearInput();
            }}
          >
            <FormLine>
              <label htmlFor="new-task-title">Title</label>
              <Input
                id="new-task-title"
                name="title"
                value={title ?? ""}
                onChange={(e) => setTitle(e.target.value)}
                type="text"
                placeholder="Example task title"
              />
            </FormLine>
            <FormLine>
              <label htmlFor="new-task-description">Description</label>
              <Textarea
                id="new-task-description"
                name="description"
                value={description ?? ""}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Example task description"
              />
            </FormLine>
            <FormLine>
              <label htmlFor="new-task-status">Status</label>
              <Select disabled={true} value={status} id="new-task-status" name="status">
                <option value="TODO">To Do</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="FOR_REVIEW">For Review</option>
                <option value="DONE">Done</option>
              </Select>
            </FormLine>
            <FormLine>
              <label htmlFor="new-task-priority">Priority</label>
              <Select
                id="new-task-priority"
                name="priority"
                value={priority ?? ""}
                onChange={(e) => setPriority(e.target.value || null)}
              >
                <option value="">No priority</option>
                <option value="LOW">Low</option>
                <option value="MEDIUM">Medium</option>
                <option value="HIGH">High</option>
                <option value="CRITICAL">Critical</option>
              </Select>
            </FormLine>
            <FormLine>
              <label htmlFor="new-task-deadline">Deadline</label>
              <Input
                id="new-task-deadline"
                name="deadline"
                value={deadline ?? ""}
                onChange={(e) => setDeadline(e.target.value)}
                type="datetime-local"
              />
            </FormLine>
          </ConfirmForm>
        </Modal>
      )}
    </Section>
  );
}

export default TasksList;
