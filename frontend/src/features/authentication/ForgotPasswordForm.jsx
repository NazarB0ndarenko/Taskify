import { useState } from "react";
// import axios from "axios";
import { Form } from "../../ui/Form";
import { FormLine } from "../../ui/FormLine";
import { AppLink } from "../../ui/AppLink";
import Button from "../../ui/Button";
import Input from "../../ui/Input";

export const ForgotPasswordForm = () => {
  const [email, setEmail] = useState("");

  return (
    <Form>
      <FormLine>
        <label htmlFor="forgot-email">Email</label>
        <Input
          id="forgot-email"
          name="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          type="text"
          placeholder="example@mail.com"
        />
      </FormLine>
      <Button>Submit</Button>
      <AppLink to="/login">Sign in</AppLink>
      <AppLink to="/register">Create account</AppLink>
    </Form>
  );
};
