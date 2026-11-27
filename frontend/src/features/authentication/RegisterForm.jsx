import { useState } from "react";
import toast from "react-hot-toast";
import { Form } from "../../ui/Form";
import { FormLine } from "../../ui/FormLine";
import { AppLink } from "../../ui/AppLink";
import Button from "../../ui/Button";
import Input from "../../ui/Input";
import axios from "axios";
import { errorParser } from "../../helpers/functions";
import GoogleLoginButton from "./GoogleLoginButton";
import { Navigate } from "react-router-dom";
import { useAuthContext } from "../../context/AuthContext";

export const RegisterForm = () => {
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [firstName, setFirstName] = useState("");
  const [lastName, setLastName] = useState("");

  const { user } = useAuthContext();

  function cleanInputs() {
    setEmail("");
    setPassword("");
    setFirstName("");
    setLastName("");
  }

  async function register(e) {
    e.preventDefault();
    const API_ENDPOINT = `${process.env.REACT_APP_API_URL}/sign-up`;
    try {
      const response = await axios.post(API_ENDPOINT, {
        email,
        password,
        firstName,
        lastName,
      });
      toast.success(<p>{response.data}</p>);
      cleanInputs();
    } catch (e) {
      errorParser(e);
    }
  }

  // signed-in users (e.g. right after Google sign-up) do not need this page
  if (user) return <Navigate to="/" />;

  return (
    <Form onSubmit={register}>
      <FormLine>
        <label htmlFor="register-email">Email</label>
        <Input
          id="register-email"
          name="email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          type="text"
          placeholder="example@mail.com"
        />
      </FormLine>
      <FormLine>
        <label htmlFor="register-password">Password</label>
        <Input
          id="register-password"
          name="password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          type="password"
          placeholder="● ● ● ● ● ● ● ● ● "
        />
      </FormLine>
      <FormLine>
        <label htmlFor="register-firstName">First name</label>
        <Input
          id="register-firstName"
          name="firstName"
          value={firstName}
          onChange={(e) => setFirstName(e.target.value)}
          type="text"
          placeholder="Name"
        />
      </FormLine>
      <FormLine>
        <label htmlFor="register-lastName">Last name</label>
        <Input
          id="register-lastName"
          name="lastName"
          value={lastName}
          onChange={(e) => setLastName(e.target.value)}
          type="text"
          placeholder="Surname"
        />
      </FormLine>
      <Button>Submit</Button>
      <GoogleLoginButton label="Sign up with Google" />
      <AppLink to="/login">Sign in</AppLink>
    </Form>
  );
};
