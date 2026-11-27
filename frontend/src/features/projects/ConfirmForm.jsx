import styled from "styled-components";
import Button from "../../ui/Button";
import { Form } from "../../ui/Form";
import { useModalContext } from "../../ui/Modal";
import Heading from "../../ui/Heading";
import { errorParser } from "../../helpers/functions";
import { useAuthContext } from "../../context/AuthContext";

const BtnHolder = styled.div`
  display: flex;
  flex-wrap: wrap;
  gap: 1rem;
  justify-content: center;
  margin-top: 1rem;
`;

const HeadingWrapper = styled.div`
  text-align: center;
  margin-bottom: 1.6rem;
  /* keep the title clear of the dialog's close button */
  padding: 0 2.4rem;
`;

function ConfirmForm({ action, children, width = 30, heading }) {
  const { logout } = useAuthContext();
  const { close } = useModalContext();

  async function onSubmit(event) {
    event.preventDefault();
    try {
      await action();
      close();
    } catch (e) {
      errorParser(e, logout);
    }
  }

  return (
    <Form style={{ maxWidth: `${width}rem` }} onSubmit={onSubmit}>
      {heading && (
        <HeadingWrapper>
          <Heading as="h2">{heading}</Heading>
        </HeadingWrapper>
      )}
      {children}
      <BtnHolder>
        <Button variation="primary">Confirm</Button>
        {/* type="button": otherwise Cancel would submit the form and run the action */}
        <Button type="button" onClick={close} variation="danger">
          Cancel
        </Button>
      </BtnHolder>
    </Form>
  );
}

export default ConfirmForm;
