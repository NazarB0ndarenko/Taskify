import { useState } from "react";
import styled from "styled-components";
import { useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useAuthContext } from "../../context/AuthContext";
import { errorParser, formatDate } from "../../helpers/functions";
import { addComment, deleteComment } from "../services/apiTasks";
import useTaskDiscussions from "./useTaskDiscussions";
import { useProjectContext } from "../../pages/Project";
import { canDeleteComment } from "../projects/projectPermissions";
import ConfirmForm from "../projects/ConfirmForm";
import Button from "../../ui/Button";
import Heading from "../../ui/Heading";
import LoadingMessage from "../../ui/LoadingMessage";
import { Modal } from "../../ui/Modal";
import { Textarea } from "../../ui/Textarea";

const StyledTaskComments = styled.div`
  flex: 1 1 0;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1rem;

  & > button {
    align-self: flex-end;
  }
`;

const Comments = styled.div`
  max-height: 24rem;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 1rem;
`;

const Comment = styled.div`
  background-color: var(--color-brand-200);
  padding: 1rem 1.2rem;
  border-radius: var(--border-radius-md);
  overflow-wrap: anywhere;
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
`;

const Meta = styled.div`
  color: var(--color-grey-600);
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  align-items: center;
  gap: 1rem;
  font-size: 1.2rem;
`;

const DeleteButton = styled.button`
  border: none;
  background: none;
  color: var(--color-red-700);
  font-size: 1.2rem;
  cursor: pointer;
`;

const authorName = (userInfo) => {
  if (!userInfo) return "Unknown user";
  const name = `${userInfo.firstName ?? ""} ${userInfo.lastName ?? ""}`.trim();
  return name || userInfo.email;
};

/**
 * Task comments for every project member. Authors may delete their own comments, owners and managers any
 * comment (the backend checks this against the comment's own project).
 */
function TaskComments({ taskId }) {
  const { logout, user } = useAuthContext();
  const permissions = useProjectContext();
  const { comments, isLoading, isError } = useTaskDiscussions({
    taskId,
    logout,
  });
  const [comment, setComment] = useState("");
  const [isSending, setIsSending] = useState(false);
  const queryClient = useQueryClient();

  const refresh = () =>
    queryClient.invalidateQueries({ queryKey: ["task-discussions", taskId] });

  async function sendComment() {
    if (!comment.trim()) return;
    setIsSending(true);
    try {
      await addComment(taskId, { message: comment.trim() });
      setComment("");
      toast.success("Comment posted");
      refresh();
    } catch (e) {
      errorParser(e, logout);
    } finally {
      setIsSending(false);
    }
  }

  async function removeComment(messageId) {
    await deleteComment(messageId); // errors are shown by ConfirmForm
    toast.success("Comment deleted");
    refresh();
  }

  return (
    <StyledTaskComments>
      <Heading as="h5">Comments:</Heading>
      {isLoading ? (
        <LoadingMessage>Loading comments…</LoadingMessage>
      ) : isError ? (
        <p>Comments could not be loaded.</p>
      ) : comments?.length ? (
        <Comments>
          {comments.map((item) => (
            <Comment key={item.id}>
              <p>{item.message}</p>
              <Meta>
                <span>
                  {authorName(item.userInfo)} · {formatDate(item.postedAt)}
                </span>
                {canDeleteComment(permissions, item, user?.email) && (
                  <Modal
                    triggerElement={
                      <DeleteButton type="button">Delete</DeleteButton>
                    }
                  >
                    <ConfirmForm
                      heading="Delete comment?"
                      action={() => removeComment(item.id)}
                    >
                      <p>This comment will be removed for everyone.</p>
                    </ConfirmForm>
                  </Modal>
                )}
              </Meta>
            </Comment>
          ))}
        </Comments>
      ) : (
        <p>No comments yet.</p>
      )}
      <Textarea
        name="comment"
        onChange={(e) => setComment(e.target.value)}
        value={comment}
        placeholder="Leave a comment to this task..."
      />
      <Button onClick={sendComment} disabled={isSending || !comment.trim()}>
        {isSending ? "Sending…" : "Send"}
      </Button>
    </StyledTaskComments>
  );
}

export default TaskComments;
