import { useState } from "react";
import styled from "styled-components";
import { useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { errorParser } from "../../helpers/functions";
import { updateTask } from "../services/apiTasks";
import Button from "../../ui/Button";
import Field from "../../ui/Field";
import Input from "../../ui/Input";
import Select from "../../ui/Select";
import { Textarea } from "../../ui/Textarea";

export const TASK_PRIORITIES = [
  { value: "LOW", label: "Low" },
  { value: "MEDIUM", label: "Medium" },
  { value: "HIGH", label: "High" },
  { value: "CRITICAL", label: "Critical" },
];

const MAX_TITLE = 255; // tasks.title is VARCHAR(255)

const StyledForm = styled.form`
  display: flex;
  flex-direction: column;
  gap: 1.4rem;
`;

const Row = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1.4rem;
`;

const Actions = styled.div`
  display: flex;
  justify-content: flex-end;
  gap: 1rem;
`;

// "2026-03-01T12:00:00" (backend LocalDateTime) <-> "2026-03-01T12:00" (datetime-local input)
export const toInputDateTime = (value) => (value ? value.slice(0, 16) : "");
const fromInputDateTime = (value) => (value ? `${value}:00` : null);

/**
 * Edits title, description, priority and deadline. The status keeps its own control in the popup, and the
 * current status is sent along because the backend replaces every field.
 */
function TaskEditForm({ task, onDone, onSaved = () => {} }) {
  const queryClient = useQueryClient();
  const { logout } = useAuthContext();
  const [title, setTitle] = useState(task.title || "");
  const [description, setDescription] = useState(task.description || "");
  const [priority, setPriority] = useState(task.priority || "");
  const [deadline, setDeadline] = useState(toInputDateTime(task.deadline));
  const [isSaving, setIsSaving] = useState(false);

  async function onSubmit(e) {
    e.preventDefault();
    if (!title.trim()) {
      toast.error("Title cannot be empty");
      return;
    }
    setIsSaving(true);
    try {
      const updated = await updateTask(task.id, {
        title: title.trim(),
        description: description.trim() || null,
        status: task.status,
        priority: priority || null,
        deadline: fromInputDateTime(deadline),
      });
      toast.success("Task updated");
      onSaved(updated);
      // the popup shows the saved task right away; the board refreshes from the server
      queryClient.invalidateQueries({ queryKey: ["tasks"] });
      onDone();
    } catch (error) {
      errorParser(error, logout);
      setIsSaving(false);
    }
  }

  return (
    <StyledForm onSubmit={onSubmit} aria-label="Edit task">
      <Field>
        Title
        <Input
          name="title"
          value={title}
          maxLength={MAX_TITLE}
          required
          onChange={(e) => setTitle(e.target.value)}
        />
      </Field>
      <Field>
        Description
        <Textarea
          name="description"
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder="What needs to be done?"
        />
      </Field>
      <Row>
        <Field>
          Priority
          <Select
            name="priority"
            value={priority}
            onChange={(e) => setPriority(e.target.value)}
          >
            <option value="">No priority</option>
            {TASK_PRIORITIES.map((option) => (
              <option key={option.value} value={option.value}>
                {option.label}
              </option>
            ))}
          </Select>
        </Field>
        <Field>
          Deadline
          <Input
            type="datetime-local"
            name="deadline"
            value={deadline}
            onChange={(e) => setDeadline(e.target.value)}
          />
        </Field>
      </Row>
      <Actions>
        <Button
          type="button"
          variation="secondary"
          onClick={onDone}
          disabled={isSaving}
        >
          Cancel
        </Button>
        <Button disabled={isSaving || !title.trim()}>
          {isSaving ? "Saving…" : "Save changes"}
        </Button>
      </Actions>
    </StyledForm>
  );
}

export default TaskEditForm;
