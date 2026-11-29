import { useRef, useState } from "react";
import styled from "styled-components";
import { useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { errorParser } from "../../helpers/functions";
import { submitReport } from "../services/apiReports";
import { REPORT_TYPES } from "./reportLabels";
import Button from "../../ui/Button";
import Field from "../../ui/Field";
import Input from "../../ui/Input";
import Select from "../../ui/Select";
import { Textarea } from "../../ui/Textarea";

// limits enforced by the backend (CreateReportDto, EvidenceServiceWithS3, multipart config)
const MAX_FILES = 3;
const MAX_FILE_SIZE = 2 * 1024 * 1024;
const MAX_DESCRIPTION = 1000;
const ACCEPTED_FILES = ".jpg,.jpeg,.png,.pdf";

const StyledForm = styled.form`
  display: flex;
  flex-direction: column;
  gap: 1.6rem;
`;

const Row = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1.6rem;
`;

const Actions = styled.div`
  display: flex;
  justify-content: flex-end;
`;

/** Checks attachments against the backend's limits before uploading. */
export function validateFiles(files) {
  if (files.length > MAX_FILES) return `You can attach up to ${MAX_FILES} files.`;
  const tooBig = files.find((file) => file.size > MAX_FILE_SIZE);
  if (tooBig) return `${tooBig.name} is larger than 2 MB.`;
  return null;
}

function ReportForm() {
  const queryClient = useQueryClient();
  const { logout } = useAuthContext();
  const fileInput = useRef(null);
  const [accused, setAccused] = useState("");
  const [reportType, setReportType] = useState(REPORT_TYPES[0].value);
  const [description, setDescription] = useState("");
  const [files, setFiles] = useState([]);
  const [isSubmitting, setIsSubmitting] = useState(false);

  function chooseFiles(e) {
    const chosen = [...e.target.files];
    const problem = validateFiles(chosen);
    if (problem) {
      toast.error(problem);
      e.target.value = "";
      setFiles([]);
      return;
    }
    setFiles(chosen);
  }

  function reset() {
    setAccused("");
    setReportType(REPORT_TYPES[0].value);
    setDescription("");
    setFiles([]);
    if (fileInput.current) fileInput.current.value = "";
  }

  async function onSubmit(e) {
    e.preventDefault();
    setIsSubmitting(true);
    try {
      await submitReport(
        { accused: accused.trim(), reportType, description: description.trim(), files },
        queryClient
      );
      reset();
    } catch (error) {
      errorParser(error, logout);
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <StyledForm onSubmit={onSubmit} aria-label="Report a user">
      <Row>
        <Field>
          Email of the user
          <Input
            type="email"
            name="accused"
            required
            value={accused}
            onChange={(e) => setAccused(e.target.value)}
            placeholder="user@example.com"
          />
        </Field>
        <Field>
          Reason
          <Select
            name="reportType"
            value={reportType}
            onChange={(e) => setReportType(e.target.value)}
          >
            {REPORT_TYPES.map((type) => (
              <option key={type.value} value={type.value}>
                {type.label}
              </option>
            ))}
          </Select>
        </Field>
      </Row>
      <Field>
        Description <small>(optional)</small>
        <Textarea
          name="description"
          maxLength={MAX_DESCRIPTION}
          value={description}
          onChange={(e) => setDescription(e.target.value)}
          placeholder="What happened? Where can moderators see it?"
        />
        <small>
          {description.length}/{MAX_DESCRIPTION}
        </small>
      </Field>
      <Field>
        Evidence <small>(optional, up to 3 files: JPG, PNG or PDF, 2 MB each)</small>
        <input
          ref={fileInput}
          type="file"
          name="evidences"
          multiple
          accept={ACCEPTED_FILES}
          onChange={chooseFiles}
        />
      </Field>
      <Actions>
        <Button disabled={isSubmitting || !accused.trim()}>
          {isSubmitting ? "Sending…" : "Send report"}
        </Button>
      </Actions>
    </StyledForm>
  );
}

export default ReportForm;
